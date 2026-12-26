package antan.cobblemonchess.chess;

import java.util.Optional;

public record GameResult(GameEndReason reason, PieceColor winningColor) {
    public static GameResult win(GameEndReason reason, PieceColor winner) {
        return new GameResult(reason, winner);
    }

    public static GameResult draw(GameEndReason reason) {
        return new GameResult(reason, null);
    }

    public Optional<PieceColor> winner() {
        return Optional.ofNullable(winningColor);
    }
}
