package antan.cobblemonchess.arena;

import antan.cobblemonchess.chess.PieceColor;
import antan.cobblemonchess.chess.Square;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public record ArenaBoard(int slot, BlockPos origin, int squareSize) {
    private static final int SEAT_HEIGHT = 5;

    public int width() {
        return Square.BOARD_SIZE * squareSize;
    }

    public BlockPos squareCorner(Square square) {
        return origin.offset((Square.BOARD_SIZE - 1 - square.file()) * squareSize, 0, square.rank() * squareSize);
    }

    public Vec3 squareCenter(Square square) {
        BlockPos corner = squareCorner(square);
        return new Vec3(corner.getX() + squareSize / 2.0, corner.getY() + 1.0, corner.getZ() + squareSize / 2.0);
    }

    public BlockPos seatFloor(PieceColor color) {
        int z = color == PieceColor.WHITE ? -4 : width() + 3;
        return origin.offset(width() / 2, SEAT_HEIGHT, z);
    }

    public Vec3 seat(PieceColor color) {
        return Vec3.atBottomCenterOf(seatFloor(color).above());
    }

    public Vec3 spectatorPoint() {
        return Vec3.atBottomCenterOf(origin.offset(-4, 10, width() / 2));
    }

    public Vec3 center() {
        return Vec3.atBottomCenterOf(origin.offset(width() / 2, 0, width() / 2));
    }
}
