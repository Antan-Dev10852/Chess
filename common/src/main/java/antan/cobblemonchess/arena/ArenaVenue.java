package antan.cobblemonchess.arena;

import antan.cobblemonchess.CobblemonChess;
import antan.cobblemonchess.chess.MoveResult;
import antan.cobblemonchess.chess.PieceColor;
import antan.cobblemonchess.config.BoardStyle;
import antan.cobblemonchess.config.ConfigManager;
import antan.cobblemonchess.config.DefaultBoardStyles;
import antan.cobblemonchess.config.ServerConfig;
import antan.cobblemonchess.match.ChessData;
import antan.cobblemonchess.match.Match;
import antan.cobblemonchess.match.MatchVenue;
import antan.cobblemonchess.piece.PieceSpeciesResolver;
import antan.cobblemonchess.piece.StandardPieceSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class ArenaVenue implements MatchVenue {
    public static final ResourceKey<Level> DIMENSION =
            ResourceKey.create(Registries.DIMENSION, CobblemonChess.id("arena"));
    private static final int BOARD_HEIGHT = 64;
    private static final float SEAT_PITCH = 35.0F;

    private final Map<UUID, Arena> arenas = new HashMap<>();

    @Override
    public boolean open(Match match, ServerPlayer white, ServerPlayer black) {
        ServerLevel level = white.server.getLevel(DIMENSION);
        if (level == null) {
            CobblemonChess.LOGGER.error("Arena dimension {} is not loaded", DIMENSION.location());
            return false;
        }
        ServerConfig.Arena config = ConfigManager.server().arena;
        int slot = freeSlot();
        ArenaBoard board = new ArenaBoard(slot, new BlockPos(slot * config.spacing, BOARD_HEIGHT, 0), config.squareSize);
        Map<BlockPos, BlockState> blocks = ArenaBuilder.layout(board, ConfigManager.boardStyle(match.boardStyle()));
        ChessData.get(white.server).addBoard(board.origin(), board.squareSize());
        ArenaBuilder.place(level, blocks);
        PieceSpeciesResolver.repairAll();
        PieceBoard pieces = new PieceBoard(level, board, ConfigManager.pieceSet(match.pieceSet(PieceColor.WHITE)),
                ConfigManager.pieceSet(match.pieceSet(PieceColor.BLACK)), match.shiny());
        BoardStyle style = ConfigManager.boardStyle(match.boardStyle());
        pieces.setAmbient(style.ambient != null ? style.ambient : DefaultBoardStyles.ambient(match.boardStyle()));
        for (PieceColor color : PieceColor.values()) {
            String setName = match.pieceSet(color);
            String trail = ConfigManager.pieceSet(setName).trail;
            pieces.setTrail(color, trail != null ? trail : StandardPieceSet.trail(setName));
        }
        arenas.put(match.id(), new Arena(board, blocks, pieces));
        pieces.populate(match.game().position());
        seat(level, white, board, PieceColor.WHITE);
        seat(level, black, board, PieceColor.BLACK);
        return true;
    }

    @Override
    public void move(MinecraftServer server, Match match, MoveResult result) {
        Arena arena = arenas.get(match.id());
        if (arena != null) {
            arena.pieces().apply(result, match.game().position());
        }
    }

    @Override
    public boolean view(Match match, ServerPlayer spectator, String mode) {
        Arena arena = arenas.get(match.id());
        ServerLevel level = spectator.server.getLevel(DIMENSION);
        if (arena == null || level == null) {
            return false;
        }
        ArenaBoard board = arena.board();
        switch (mode) {
            case "white" -> teleport(level, spectator, board.seat(PieceColor.WHITE).add(0.0, 4.0, 0.0), 0.0F, 35.0F);
            case "black" -> teleport(level, spectator, board.seat(PieceColor.BLACK).add(0.0, 4.0, 0.0), 180.0F, 35.0F);
            case "top" -> teleport(level, spectator, board.center().add(0.0, board.width() + 6.0, 0.0), 0.0F, 90.0F);
            default -> teleport(level, spectator, board.spectatorPoint(), -90.0F, SEAT_PITCH);
        }
        return true;
    }

    @Override
    public void reset(Match match) {
        Arena arena = arenas.get(match.id());
        if (arena != null) {
            arena.pieces().reset(match.game());
        }
    }

    @Override
    public void refresh(Match match) {
        Arena arena = arenas.get(match.id());
        if (arena != null) {
            arena.pieces().refresh(match.game());
        }
    }

    @Override
    public Optional<ArenaBoard> board(Match match) {
        return Optional.ofNullable(arenas.get(match.id())).map(Arena::board);
    }

    @Override
    public void tick(MinecraftServer server) {
        arenas.values().forEach(arena -> arena.pieces().tick());
    }

    @Override
    public boolean spectate(Match match, ServerPlayer spectator) {
        Arena arena = arenas.get(match.id());
        ServerLevel level = spectator.server.getLevel(DIMENSION);
        if (arena == null || level == null) {
            return false;
        }
        spectator.stopRiding();
        spectator.setGameMode(GameType.SPECTATOR);
        teleport(level, spectator, arena.board().spectatorPoint(), -90.0F, SEAT_PITCH);
        return true;
    }

    @Override
    public void contain(MinecraftServer server, Match match) {
        Arena arena = arenas.get(match.id());
        ServerLevel level = server.getLevel(DIMENSION);
        if (arena == null || level == null) {
            return;
        }
        ArenaBoard board = arena.board();
        for (PieceColor color : PieceColor.values()) {
            ServerPlayer player = server.getPlayerList().getPlayer(match.player(color));
            if (player != null && player.isAlive() && (player.level() != level || !withinBounds(player, board))) {
                seat(level, player, board, color);
            }
        }
        double limit = board.width() + 32.0;
        for (UUID spectatorId : match.spectators()) {
            ServerPlayer spectator = server.getPlayerList().getPlayer(spectatorId);
            if (spectator != null && (spectator.level() != level
                    || spectator.position().distanceToSqr(board.center()) > limit * limit)) {
                spectate(match, spectator);
            }
        }
    }

    @Override
    public void close(MinecraftServer server, Match match) {
        Arena arena = arenas.remove(match.id());
        ServerLevel level = server.getLevel(DIMENSION);
        if (arena != null && level != null) {
            arena.pieces().clear();
            returnDroppedItems(server, level, match, arena.board());
            ArenaBuilder.clear(level, arena.blocks());
            ChessData.get(server).removeBoard(arena.board().origin());
        }
    }

    @Override
    public void recover(MinecraftServer server) {
        ServerLevel level = server.getLevel(DIMENSION);
        if (level == null) {
            return;
        }
        ChessData data = ChessData.get(server);
        data.builtBoards().forEach(entry -> {
            ArenaBoard board = new ArenaBoard(0, entry.getKey(), entry.getValue());
            ArenaBuilder.clear(level, ArenaBuilder.layout(board, ConfigManager.boardStyle(DefaultBoardStyles.DEFAULT)));
            data.removeBoard(entry.getKey());
            CobblemonChess.LOGGER.info("Cleared a leftover chess board at {}", entry.getKey());
        });
    }

    private static void returnDroppedItems(MinecraftServer server, ServerLevel level, Match match, ArenaBoard board) {
        for (PieceColor color : PieceColor.values()) {
            ServerPlayer player = server.getPlayerList().getPlayer(match.player(color));
            if (player == null) {
                continue;
            }
            AABB area = new AABB(board.seatFloor(color)).inflate(3.0);
            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, area)) {
                player.getInventory().placeItemBackInInventory(item.getItem().copy());
                item.discard();
            }
        }
    }

    private static boolean withinBounds(ServerPlayer player, ArenaBoard board) {
        double reach = board.width() / 2.0 + 16.0;
        Vec3 center = board.center();
        return Math.abs(player.getX() - center.x) <= reach && Math.abs(player.getZ() - center.z) <= reach
                && player.getY() >= board.origin().getY() - 1 && player.getY() <= board.origin().getY() + 40;
    }

    private void seat(ServerLevel level, ServerPlayer player, ArenaBoard board, PieceColor color) {
        player.stopRiding();
        player.setGameMode(GameType.ADVENTURE);
        player.getAbilities().mayfly = true;
        player.onUpdateAbilities();
        teleport(level, player, board.seat(color), color == PieceColor.WHITE ? 0.0F : 180.0F, SEAT_PITCH);
    }

    private static void teleport(ServerLevel level, ServerPlayer player, Vec3 position, float yaw, float pitch) {
        player.teleportTo(level, position.x, position.y, position.z, yaw, pitch);
        player.resetFallDistance();
    }

    private int freeSlot() {
        int slot = 0;
        while (isUsed(slot)) {
            slot++;
        }
        return slot;
    }

    private boolean isUsed(int slot) {
        return arenas.values().stream().anyMatch(arena -> arena.board().slot() == slot);
    }

    private record Arena(ArenaBoard board, Map<BlockPos, BlockState> blocks, PieceBoard pieces) {
    }
}
