package antan.cobblemonchess.match;

import antan.cobblemonchess.arena.ArenaVenue;
import antan.cobblemonchess.chess.ChessClock;
import antan.cobblemonchess.chess.ChessGame;
import antan.cobblemonchess.chess.GameResult;
import antan.cobblemonchess.chess.Move;
import antan.cobblemonchess.chess.MoveResult;
import antan.cobblemonchess.chess.PieceColor;
import antan.cobblemonchess.config.ConfigManager;
import antan.cobblemonchess.config.ServerConfig;
import antan.cobblemonchess.network.BoardStatePayload;
import antan.cobblemonchess.network.ChessNetworking;
import antan.cobblemonchess.network.ClockPresetIds;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class MatchManager {
    private static final Map<UUID, Match> BY_PLAYER = new HashMap<>();
    private static final Set<UUID> PENDING_RETURNS = new HashSet<>();
    private static final Map<Match, Integer> ENDING = new HashMap<>();
    private static final Map<UUID, Integer> DISCONNECTED = new HashMap<>();
    private static final MatchVenue VENUE = new ArenaVenue();

    private MatchManager() {
    }

    public static Optional<Match> matchOf(UUID playerId) {
        return Optional.ofNullable(BY_PLAYER.get(playerId));
    }

    public static boolean start(ServerPlayer white, ServerPlayer black, String boardStyle,
                                String whiteSet, String blackSet) {
        return start(white, black, boardStyle, whiteSet, blackSet, ClockPresetIds.STANDARD, false);
    }

    public static boolean start(ServerPlayer white, ServerPlayer black, String boardStyle,
                                String whiteSet, String blackSet, String preset, boolean shiny) {
        if (BY_PLAYER.containsKey(white.getUUID()) || BY_PLAYER.containsKey(black.getUUID())) {
            return false;
        }
        ServerConfig config = ConfigManager.server();
        if (matches().size() >= config.arena.maxMatches) {
            return false;
        }
        ChessClock clock = ClockPreset.resolve(ClockPresetIds.sanitize(preset), config).create();
        Match match = new Match(white.getUUID(), black.getUUID(),
                new ChessGame(config.rules.automaticDrawClaims), clock, Util.getMillis());

        match.setName(PieceColor.WHITE, white.getGameProfile().getName());
        match.setName(PieceColor.BLACK, black.getGameProfile().getName());
        match.setPieceSet(PieceColor.WHITE, whiteSet);
        match.setPieceSet(PieceColor.BLACK, blackSet);
        match.setBoardStyle(boardStyle);
        match.setShiny(shiny);
        ChessData data = ChessData.get(white.server);
        leave(white);
        leave(black);
        data.putReturnPoint(white.getUUID(), ReturnPoint.of(white));
        data.putReturnPoint(black.getUUID(), ReturnPoint.of(black));
        BY_PLAYER.put(white.getUUID(), match);
        BY_PLAYER.put(black.getUUID(), match);
        if (!VENUE.open(match, white, black)) {
            release(white.server, match);
            return false;
        }
        white.server.overworld().getDataStorage().save();
        sync(white.server, match);
        white.sendSystemMessage(Component.translatable("match.cobblemonchess.start.white", black.getDisplayName()));
        black.sendSystemMessage(Component.translatable("match.cobblemonchess.start.black", white.getDisplayName()));
        return true;
    }

    public static boolean move(ServerPlayer player, Move move) {
        Match match = BY_PLAYER.get(player.getUUID());
        if (match == null) {
            return false;
        }
        match.updateClock(Util.getMillis());
        if (match.game().isOver()) {
            finishIfOver(player.server, match);
            return false;
        }
        if (match.colorOf(player.getUUID()).orElse(null) != match.game().position().sideToMove()) {
            return false;
        }
        Optional<MoveResult> played = match.game().play(move);
        if (played.isEmpty()) {
            return false;
        }
        MoveResult result = played.get();
        match.clock().ifPresent(ChessClock::press);
        VENUE.move(player.server, match, result);
        String suffix = result.check() ? "check" : "normal";
        broadcast(player.server, match, Component.translatable("match.cobblemonchess.move." + suffix,
                player.getDisplayName(), move.from().notation(), move.to().notation()));
        finishIfOver(player.server, match);
        sync(player.server, match);
        return true;
    }

    public static boolean resign(ServerPlayer player) {
        return act(player, (match, color) -> match.game().resign(color));
    }

    public static boolean offerDraw(ServerPlayer player) {
        return act(player, (match, color) -> {
            match.game().offerDraw(color);
            if (!match.game().isOver()) {
                broadcast(player.server, match,
                        Component.translatable("match.cobblemonchess.draw.offered", player.getDisplayName()));
            }
        });
    }

    public static boolean declineDraw(ServerPlayer player) {
        return act(player, (match, color) -> match.game().declineDraw(color));
    }

    public static void cancel(MinecraftServer server, Match match) {
        broadcast(server, match, Component.translatable("match.cobblemonchess.cancelled"));
        release(server, match);
    }

    public static List<Match> activeMatches() {
        return matches();
    }

    public static boolean view(ServerPlayer player, String mode) {
        Optional<Match> match = watched(player.getUUID());
        return match.isPresent() && VENUE.view(match.get(), player, mode);
    }

    public static boolean undo(ServerPlayer player) {
        Match match = BY_PLAYER.get(player.getUUID());
        if (match == null || match.game().isOver()) {
            return false;
        }
        PieceColor color = match.colorOf(player.getUUID()).orElse(null);
        if (color == null) {
            return false;
        }
        if (match.game().undoOffer().map(offer -> offer != color).orElse(false)) {
            int count = match.game().acceptUndo(color);
            if (count == 0) {
                return false;
            }
            match.clock().ifPresent(clock -> clock.revert(count));
            VENUE.reset(match);
            broadcast(player.server, match, Component.translatable("match.cobblemonchess.undo.done", count));
        } else {
            if (!match.game().offerUndo(color)) {
                return false;
            }
            broadcast(player.server, match,
                    Component.translatable("match.cobblemonchess.undo.offered", player.getDisplayName()));
        }
        sync(player.server, match);
        return true;
    }

    public static boolean declineUndo(ServerPlayer player) {
        return act(player, (match, color) -> match.game().declineUndo(color));
    }

    public static boolean claimDraw(ServerPlayer player) {
        Match match = BY_PLAYER.get(player.getUUID());
        if (match == null) {
            return false;
        }
        boolean claimed = match.game().claimDraw(match.colorOf(player.getUUID()).orElseThrow());
        finishIfOver(player.server, match);
        sync(player.server, match);
        return claimed;
    }

    public static boolean spectate(ServerPlayer spectator, ServerPlayer target) {
        ServerConfig.Spectators config = ConfigManager.server().spectators;
        Match match = BY_PLAYER.get(target.getUUID());
        if (!config.enabled || match == null || BY_PLAYER.containsKey(spectator.getUUID())
                || watched(spectator.getUUID()).isPresent() || !spectator.isAlive()
                || match.spectators().size() >= config.maxPerMatch) {
            return false;
        }
        ChessData data = ChessData.get(spectator.server);
        data.putReturnPoint(spectator.getUUID(), ReturnPoint.of(spectator));
        match.addSpectator(spectator.getUUID());
        if (!VENUE.spectate(match, spectator)) {
            leave(spectator);
            return false;
        }
        spectator.sendSystemMessage(Component.translatable("match.cobblemonchess.spectate"));
        sync(spectator.server, match);
        return true;
    }

    public static boolean leave(ServerPlayer spectator) {
        Optional<Match> match = watched(spectator.getUUID());
        if (match.isEmpty()) {
            return false;
        }
        match.get().removeSpectator(spectator.getUUID());
        ChessNetworking.send(spectator, BoardStatePayload.inactive());
        returnPlayer(spectator.server, spectator);
        return true;
    }

    public static boolean isProtected(UUID playerId) {
        return BY_PLAYER.containsKey(playerId) || watched(playerId).isPresent();
    }

    public static void tick(MinecraftServer server) {
        RematchManager.tick(server);
        long now = Util.getMillis();
        VENUE.tick(server);
        expireDisconnected(server);
        List<Match> due = ENDING.entrySet().stream()
                .filter(entry -> server.getTickCount() >= entry.getValue())
                .map(Map.Entry::getKey)
                .toList();
        due.forEach(match -> release(server, match));
        for (Match match : matches()) {
            match.updateClock(now);
            finishIfOver(server, match);
            if (server.getTickCount() % 10 == 0 && BY_PLAYER.containsValue(match)) {
                VENUE.contain(server, match);
                sync(server, match);
            }
        }
        PENDING_RETURNS.removeIf(playerId -> {
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player == null || isProtected(playerId)) {
                return true;
            }
            if (!player.isAlive()) {
                return false;
            }
            returnPlayer(server, player);
            evacuate(server, player);
            return true;
        });
    }

    public static void recover(MinecraftServer server) {
        VENUE.recover(server);
    }

    public static void playerJoined(ServerPlayer player) {
        PENDING_RETURNS.add(player.getUUID());
        Match match = BY_PLAYER.get(player.getUUID());
        if (match != null && DISCONNECTED.remove(player.getUUID()) != null) {
            broadcast(player.server, match,
                    Component.translatable("match.cobblemonchess.reconnected", player.getDisplayName()));
        }
    }

    public static void playerQuit(ServerPlayer player) {
        leave(player);
        Match match = BY_PLAYER.get(player.getUUID());
        if (match == null) {
            return;
        }
        MinecraftServer server = player.server;
        PieceColor color = match.colorOf(player.getUUID()).orElseThrow();
        if (match.game().isOver()) {
            release(server, match);
            return;
        }
        if (DISCONNECTED.containsKey(match.player(color.opposite()))) {
            release(server, match);
            return;
        }
        int grace = ConfigManager.server().disconnect.graceSeconds;
        if (grace == 0) {
            forfeit(server, match, color);
            release(server, match);
            return;
        }
        DISCONNECTED.put(player.getUUID(), server.getTickCount() + grace * 20);
        broadcast(server, match,
                Component.translatable("match.cobblemonchess.disconnected", player.getDisplayName(), grace));
    }

    public static void shutdown(MinecraftServer server) {
        for (Match match : matches()) {
            if (!match.game().isOver()) {
                broadcast(server, match, Component.translatable("match.cobblemonchess.cancelled"));
            }
            release(server, match);
        }
        BY_PLAYER.clear();
        DISCONNECTED.clear();
        ENDING.clear();
        PENDING_RETURNS.clear();
    }

    private static void forfeit(MinecraftServer server, Match match, PieceColor color) {
        match.game().abandon(color);
        finishIfOver(server, match);
    }

    private static void expireDisconnected(MinecraftServer server) {
        List<UUID> expired = DISCONNECTED.entrySet().stream()
                .filter(entry -> server.getTickCount() >= entry.getValue())
                .map(Map.Entry::getKey)
                .toList();
        for (UUID playerId : expired) {
            DISCONNECTED.remove(playerId);
            Match match = BY_PLAYER.get(playerId);
            if (match != null) {
                forfeit(server, match, match.colorOf(playerId).orElseThrow());
                sync(server, match);
            }
        }
    }

    private static List<Match> matches() {
        return new ArrayList<>(new HashSet<>(BY_PLAYER.values()));
    }

    private static boolean act(ServerPlayer player, MatchAction action) {
        Match match = BY_PLAYER.get(player.getUUID());
        if (match == null) {
            return false;
        }
        action.apply(match, match.colorOf(player.getUUID()).orElseThrow());
        finishIfOver(player.server, match);
        sync(player.server, match);
        return true;
    }

    private static void finishIfOver(MinecraftServer server, Match match) {
        Optional<GameResult> result = match.game().result();
        if (result.isEmpty() || ENDING.containsKey(match)
                || BY_PLAYER.get(match.player(PieceColor.WHITE)) != match) {
            return;
        }
        announce(server, match, result.get());
        if (ConfigManager.server().records.enabled) {
            record(ChessData.get(server), match, result.get());
        }
        ENDING.put(match, server.getTickCount() + ConfigManager.server().arena.endDelaySeconds * 20);
        RematchManager.offer(server, match);
    }

    private static void announce(MinecraftServer server, Match match, GameResult result) {
        Component reason = Component.translatable(
                "match.cobblemonchess.reason." + result.reason().name().toLowerCase(Locale.ROOT));
        for (PieceColor color : PieceColor.values()) {
            ServerPlayer player = server.getPlayerList().getPlayer(match.player(color));
            if (player != null) {
                String outcome = result.winner().map(winner -> winner == color ? "win" : "loss").orElse("draw");
                player.sendSystemMessage(Component.translatable("match.cobblemonchess.end." + outcome, reason));
            }
        }
    }

    private static void record(ChessData data, Match match, GameResult result) {
        int whiteRating = data.record(match.player(PieceColor.WHITE)).rating();
        int blackRating = data.record(match.player(PieceColor.BLACK)).rating();
        double whiteScore = result.winner().map(winner -> winner == PieceColor.WHITE ? 1.0 : 0.0).orElse(0.5);
        double expected = 1.0 / (1.0 + Math.pow(10.0, (blackRating - whiteRating) / 400.0));
        int delta = (int) Math.round(32.0 * (whiteScore - expected));
        for (PieceColor color : PieceColor.values()) {
            int change = color == PieceColor.WHITE ? delta : -delta;
            data.updateRecord(match.player(color), record -> (result.winner()
                    .map(winner -> winner == color ? record.withWin() : record.withLoss())
                    .orElseGet(record::withDraw)).withRating(record.rating() + change));
        }
    }

    private static void release(MinecraftServer server, Match match) {
        ENDING.remove(match);
        DISCONNECTED.remove(match.player(PieceColor.WHITE));
        DISCONNECTED.remove(match.player(PieceColor.BLACK));
        VENUE.close(server, match);
        for (UUID spectatorId : match.spectators()) {
            match.removeSpectator(spectatorId);
            dismiss(server, spectatorId);
            sendBack(server, spectatorId);
        }
        for (PieceColor color : PieceColor.values()) {
            UUID playerId = match.player(color);
            BY_PLAYER.remove(playerId);
            dismiss(server, playerId);
            sendBack(server, playerId);
        }
    }

    private static void sync(MinecraftServer server, Match match) {
        VENUE.refresh(match);
        VENUE.board(match).ifPresent(board -> MatchSync.send(server, match, board));
    }

    private static void dismiss(MinecraftServer server, UUID playerId) {
        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (player != null) {
            ChessNetworking.send(player, BoardStatePayload.inactive());
        }
    }

    private static void sendBack(MinecraftServer server, UUID playerId) {
        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (player != null && player.isAlive()) {
            returnPlayer(server, player);
        } else if (player != null) {
            PENDING_RETURNS.add(playerId);
        }
    }

    private static void evacuate(MinecraftServer server, ServerPlayer player) {
        if (player.level().dimension() != ArenaVenue.DIMENSION) {
            return;
        }
        BlockPos spawn = server.overworld().getSharedSpawnPos();
        player.teleportTo(server.overworld(), spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, 0.0F, 0.0F);
    }

    private static Optional<Match> watched(UUID spectatorId) {
        return BY_PLAYER.values().stream().filter(match -> match.spectators().contains(spectatorId)).findFirst();
    }

    private static void returnPlayer(MinecraftServer server, ServerPlayer player) {
        ChessData data = ChessData.get(server);
        data.returnPoint(player.getUUID()).ifPresent(point -> {
            point.restore(player);
            data.removeReturnPoint(player.getUUID());
        });
    }

    private static void broadcast(MinecraftServer server, Match match, Component message) {
        List<UUID> audience = new ArrayList<>(match.spectators());
        audience.add(match.player(PieceColor.WHITE));
        audience.add(match.player(PieceColor.BLACK));
        for (UUID playerId : audience) {
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player != null) {
                player.sendSystemMessage(message);
            }
        }
    }

    @FunctionalInterface
    private interface MatchAction {
        void apply(Match match, PieceColor color);
    }
}
