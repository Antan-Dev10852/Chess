package antan.cobblemonchess.arena;

import antan.cobblemonchess.CobblemonChess;
import antan.cobblemonchess.chess.PieceColor;
import antan.cobblemonchess.chess.Square;
import antan.cobblemonchess.config.BoardStyle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class ArenaBuilder {
    private static final int SEAT_RADIUS = 1;
    private static final int WALL_RADIUS = 2;
    private static final int WALL_HEIGHT = 2;
    private static final int PILLAR_HEIGHT = 3;

    private ArenaBuilder() {
    }

    public static Map<BlockPos, BlockState> layout(ArenaBoard board, BoardStyle style) {
        BlockState light = block(style.light, Blocks.SMOOTH_SANDSTONE);
        BlockState dark = block(style.dark, Blocks.DARK_OAK_PLANKS);
        BlockState border = block(style.border, Blocks.POLISHED_BLACKSTONE);
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();

        for (int x = -1; x <= board.width(); x++) {
            for (int z = -1; z <= board.width(); z++) {
                if (x == -1 || z == -1 || x == board.width() || z == board.width()) {
                    blocks.put(board.origin().offset(x, 0, z), border);
                }
            }
        }
        for (int index = 0; index < Square.COUNT; index++) {
            Square square = Square.of(index);
            BlockPos corner = board.squareCorner(square);
            for (int x = 0; x < board.squareSize(); x++) {
                for (int z = 0; z < board.squareSize(); z++) {
                    blocks.put(corner.offset(x, 0, z), square.isLight() ? light : dark);
                }
            }
        }
        BlockState pillar = block(style.pillar == null ? style.border : style.pillar, Blocks.POLISHED_BLACKSTONE);
        BlockState lamp = block(style.lamp == null ? "minecraft:lantern" : style.lamp, Blocks.SEA_LANTERN);
        for (int cornerX : new int[]{-1, board.width()}) {
            for (int cornerZ : new int[]{-1, board.width()}) {
                for (int height = 1; height <= PILLAR_HEIGHT; height++) {
                    blocks.put(board.origin().offset(cornerX, height, cornerZ), pillar);
                }
                blocks.put(board.origin().offset(cornerX, PILLAR_HEIGHT + 1, cornerZ), lamp);
            }
        }
        for (PieceColor color : PieceColor.values()) {
            addSeat(blocks, board.seatFloor(color), border);
        }
        return blocks;
    }

    public static void place(ServerLevel level, Map<BlockPos, BlockState> blocks) {
        blocks.forEach((position, state) -> level.setBlock(position, state, Block.UPDATE_CLIENTS));
    }

    public static void clear(ServerLevel level, Map<BlockPos, BlockState> blocks) {
        blocks.keySet().forEach(position -> level.setBlock(position, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
    }

    private static void addSeat(Map<BlockPos, BlockState> blocks, BlockPos floor, BlockState material) {
        for (int x = -WALL_RADIUS; x <= WALL_RADIUS; x++) {
            for (int z = -WALL_RADIUS; z <= WALL_RADIUS; z++) {
                if (Math.abs(x) <= SEAT_RADIUS && Math.abs(z) <= SEAT_RADIUS) {
                    blocks.put(floor.offset(x, 0, z), material);
                } else {
                    for (int y = 1; y <= WALL_HEIGHT; y++) {
                        blocks.put(floor.offset(x, y, z), Blocks.BARRIER.defaultBlockState());
                    }
                }
            }
        }
    }

    private static BlockState block(String id, Block fallback) {
        Optional<Block> block = Optional.ofNullable(ResourceLocation.tryParse(id))
                .flatMap(BuiltInRegistries.BLOCK::getOptional);
        if (block.isEmpty()) {
            CobblemonChess.LOGGER.warn("Unknown arena block {}, using {}", id, BuiltInRegistries.BLOCK.getKey(fallback));
        }
        return block.orElse(fallback).defaultBlockState();
    }
}
