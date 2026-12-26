package antan.cobblemonchess.chess;

public record Square(int file, int rank) {
    public static final int BOARD_SIZE = 8;
    public static final int COUNT = BOARD_SIZE * BOARD_SIZE;

    public Square {
        if (!inside(file, rank)) {
            throw new IllegalArgumentException("Square outside the board: " + file + ", " + rank);
        }
    }

    public static boolean inside(int file, int rank) {
        return file >= 0 && file < BOARD_SIZE && rank >= 0 && rank < BOARD_SIZE;
    }

    public static Square of(int index) {
        return new Square(index % BOARD_SIZE, index / BOARD_SIZE);
    }

    public int index() {
        return rank * BOARD_SIZE + file;
    }

    public boolean isLight() {
        return (file + rank) % 2 != 0;
    }

    public String notation() {
        return "" + (char) ('a' + file) + (rank + 1);
    }
}
