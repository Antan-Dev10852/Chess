package antan.cobblemonchess.chess;

public record MoveResult(
        Move move,
        Piece piece,
        Piece captured,
        Square capturedSquare,
        Square rookFrom,
        Square rookTo,
        boolean check
) {
    public boolean isCapture() {
        return captured != null;
    }

    public boolean isCastling() {
        return rookFrom != null;
    }
}
