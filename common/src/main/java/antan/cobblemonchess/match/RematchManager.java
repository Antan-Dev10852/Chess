package antan.cobblemonchess.match;

import antan.cobblemonchess.chess.PieceColor;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class RematchManager {
    private static final int WINDOW_TICKS = 1200;
    private static final Map<UUID, Last> LAST = new HashMap<>();
    private static final Map<UUID, Long> REQUESTS = new HashMap<>();

    private RematchManager() {
    }

    static void offer(MinecraftServer server, Match match) {
        UUID white = match.player(PieceColor.WHITE);
        UUID black = match.player(PieceColor.BLACK);
        Last last = new Last(white, black, match.boardStyle(), match.pieceSet(PieceColor.WHITE),
                match.pieceSet(PieceColor.BLACK), match.preset(), match.shiny());
        LAST.put(white, last);
        LAST.put(black, last);
        REQUESTS.remove(white);
        REQUESTS.remove(black);
        Component button = Component.translatable("match.cobblemonchess.rematch.button").withStyle(style ->
                style.withColor(ChatFormatting.GREEN)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/cobblemonchess rematch")));
        for (UUID playerId : new UUID[]{white, black}) {
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player != null) {
                player.sendSystemMessage(button);
            }
        }
    }

    public static boolean request(ServerPlayer player) {
        Last last = LAST.get(player.getUUID());
        if (last == null || REQUESTS.containsKey(player.getUUID())) {
            return false;
        }
        MinecraftServer server = player.server;
        REQUESTS.put(player.getUUID(), (long) server.getTickCount());
        UUID opponentId = last.opponent(player.getUUID());
        ServerPlayer opponent = server.getPlayerList().getPlayer(opponentId);
        if (opponent != null && !REQUESTS.containsKey(opponentId)) {
            opponent.sendSystemMessage(Component.translatable("match.cobblemonchess.rematch.requested",
                    player.getDisplayName()));
        }
        player.sendSystemMessage(Component.translatable("match.cobblemonchess.rematch.waiting"));
        return true;
    }

    static void tick(MinecraftServer server) {
        if (REQUESTS.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Long>> iterator = REQUESTS.entrySet().iterator();
        while (iterator.hasNext()) {
            if (server.getTickCount() - iterator.next().getValue() > WINDOW_TICKS) {
                iterator.remove();
            }
        }
        for (UUID playerId : new java.util.ArrayList<>(REQUESTS.keySet())) {
            Last last = LAST.get(playerId);
            if (last == null || !REQUESTS.containsKey(playerId)) {
                continue;
            }
            UUID opponentId = last.opponent(playerId);
            if (!REQUESTS.containsKey(opponentId) || MatchManager.matchOf(playerId).isPresent()
                    || MatchManager.matchOf(opponentId).isPresent()) {
                continue;
            }
            ServerPlayer first = server.getPlayerList().getPlayer(playerId);
            ServerPlayer second = server.getPlayerList().getPlayer(opponentId);
            if (first == null || second == null) {
                continue;
            }
            REQUESTS.remove(playerId);
            REQUESTS.remove(opponentId);
            ServerPlayer white = last.black().equals(playerId) ? first : second;
            ServerPlayer black = white == first ? second : first;
            String whiteSet = white.getUUID().equals(last.black()) ? last.blackSet() : last.whiteSet();
            String blackSet = black.getUUID().equals(last.white()) ? last.whiteSet() : last.blackSet();
            if (!ChallengeManager.validate(white, black)
                    || !MatchManager.start(white, black, last.style(), whiteSet, blackSet, last.preset(), last.shiny())) {
                white.sendSystemMessage(Component.translatable("challenge.cobblemonchess.failed"));
                black.sendSystemMessage(Component.translatable("challenge.cobblemonchess.failed"));
            }
        }
    }

    private record Last(UUID white, UUID black, String style, String whiteSet, String blackSet,
                        String preset, boolean shiny) {
        UUID opponent(UUID playerId) {
            return white.equals(playerId) ? black : white;
        }
    }
}
