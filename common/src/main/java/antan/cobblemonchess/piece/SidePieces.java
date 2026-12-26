package antan.cobblemonchess.piece;

import antan.cobblemonchess.chess.PieceType;

public final class SidePieces {
    public PieceAppearance pawn;
    public PieceAppearance knight;
    public PieceAppearance bishop;
    public PieceAppearance rook;
    public PieceAppearance queen;
    public PieceAppearance king;

    public PieceAppearance get(PieceType type) {
        return switch (type) {
            case PAWN -> pawn;
            case KNIGHT -> knight;
            case BISHOP -> bishop;
            case ROOK -> rook;
            case QUEEN -> queen;
            case KING -> king;
        };
    }

    public void fillMissing(SidePieces fallback) {
        pawn = orElse(pawn, fallback.pawn);
        knight = orElse(knight, fallback.knight);
        bishop = orElse(bishop, fallback.bishop);
        rook = orElse(rook, fallback.rook);
        queen = orElse(queen, fallback.queen);
        king = orElse(king, fallback.king);
    }

    private static PieceAppearance orElse(PieceAppearance value, PieceAppearance fallback) {
        if (value == null) {
            return new PieceAppearance(fallback.species, fallback.scale);
        }
        if (value.species == null) {
            value.species = fallback.species;
        }
        return value;
    }
}
