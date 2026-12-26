package antan.cobblemonchess.match;

public record PlayerRecord(int wins, int losses, int draws, int rating) {
    public static final int START_RATING = 1000;
    public static final PlayerRecord EMPTY = new PlayerRecord(0, 0, 0, START_RATING);

    PlayerRecord withWin() {
        return new PlayerRecord(wins + 1, losses, draws, rating);
    }

    PlayerRecord withLoss() {
        return new PlayerRecord(wins, losses + 1, draws, rating);
    }

    PlayerRecord withDraw() {
        return new PlayerRecord(wins, losses, draws + 1, rating);
    }

    PlayerRecord withRating(int value) {
        return new PlayerRecord(wins, losses, draws, Math.max(100, value));
    }
}
