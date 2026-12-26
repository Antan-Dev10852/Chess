package antan.cobblemonchess.piece;

import antan.cobblemonchess.chess.PieceColor;

public final class PieceSet {
    public SidePieces white;
    public SidePieces black;
    public String trail;

    public SidePieces side(PieceColor color) {
        return color == PieceColor.WHITE ? white : black;
    }
}
