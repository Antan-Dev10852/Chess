package antan.cobblemonchess.chess;

import java.util.ArrayList;
import java.util.List;

public final class MoveGenerator {
    private static final int[][] KNIGHT_STEPS = {{1, 2}, {2, 1}, {2, -1}, {1, -2}, {-1, -2}, {-2, -1}, {-2, 1}, {-1, 2}};
    private static final int[][] STRAIGHT_STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int[][] DIAGONAL_STEPS = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    private static final PieceType[] PROMOTIONS = {PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT};

    private MoveGenerator() {
    }

    public static List<Move> legalMoves(Position position) {
        List<Move> moves = new ArrayList<>();
        for (int index = 0; index < Square.COUNT; index++) {
            moves.addAll(legalMoves(position, Square.of(index)));
        }
        return moves;
    }

    public static List<Move> legalMoves(Position position, Square from) {
        Piece piece = position.get(from);
        if (piece == null || piece.color() != position.sideToMove()) {
            return List.of();
        }
        List<Move> moves = new ArrayList<>();
        switch (piece.type()) {
            case PAWN -> pawnMoves(position, from, piece.color(), moves);
            case KNIGHT -> stepMoves(position, from, piece.color(), KNIGHT_STEPS, moves);
            case BISHOP -> slideMoves(position, from, piece.color(), DIAGONAL_STEPS, moves);
            case ROOK -> slideMoves(position, from, piece.color(), STRAIGHT_STEPS, moves);
            case QUEEN -> {
                slideMoves(position, from, piece.color(), STRAIGHT_STEPS, moves);
                slideMoves(position, from, piece.color(), DIAGONAL_STEPS, moves);
            }
            case KING -> {
                stepMoves(position, from, piece.color(), STRAIGHT_STEPS, moves);
                stepMoves(position, from, piece.color(), DIAGONAL_STEPS, moves);
                castlingMoves(position, from, piece.color(), moves);
            }
        }
        moves.removeIf(move -> isInCheck(position.apply(move), piece.color()));
        return moves;
    }

    public static boolean isInCheck(Position position, PieceColor color) {
        return isAttacked(position, position.kingSquare(color), color.opposite());
    }

    public static boolean isAttacked(Position position, Square target, PieceColor attacker) {
        int pawnRank = -Position.pawnDirection(attacker);
        return hasPiece(position, target, -1, pawnRank, attacker, PieceType.PAWN)
                || hasPiece(position, target, 1, pawnRank, attacker, PieceType.PAWN)
                || hasAny(position, target, KNIGHT_STEPS, attacker, PieceType.KNIGHT)
                || hasAny(position, target, STRAIGHT_STEPS, attacker, PieceType.KING)
                || hasAny(position, target, DIAGONAL_STEPS, attacker, PieceType.KING)
                || hasSlider(position, target, STRAIGHT_STEPS, attacker, PieceType.ROOK)
                || hasSlider(position, target, DIAGONAL_STEPS, attacker, PieceType.BISHOP);
    }

    private static boolean hasPiece(Position position, Square origin, int fileStep, int rankStep,
                                    PieceColor color, PieceType type) {
        int file = origin.file() + fileStep;
        int rank = origin.rank() + rankStep;
        if (!Square.inside(file, rank)) {
            return false;
        }
        Piece piece = position.get(new Square(file, rank));
        return piece != null && piece.color() == color && piece.type() == type;
    }

    private static boolean hasAny(Position position, Square origin, int[][] steps, PieceColor color, PieceType type) {
        for (int[] step : steps) {
            if (hasPiece(position, origin, step[0], step[1], color, type)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasSlider(Position position, Square origin, int[][] steps, PieceColor color, PieceType type) {
        for (int[] step : steps) {
            int file = origin.file() + step[0];
            int rank = origin.rank() + step[1];
            while (Square.inside(file, rank)) {
                Piece piece = position.get(new Square(file, rank));
                if (piece != null) {
                    if (piece.color() == color && (piece.type() == type || piece.type() == PieceType.QUEEN)) {
                        return true;
                    }
                    break;
                }
                file += step[0];
                rank += step[1];
            }
        }
        return false;
    }

    private static void stepMoves(Position position, Square from, PieceColor color, int[][] steps, List<Move> moves) {
        for (int[] step : steps) {
            int file = from.file() + step[0];
            int rank = from.rank() + step[1];
            if (!Square.inside(file, rank)) {
                continue;
            }
            Square to = new Square(file, rank);
            Piece target = position.get(to);
            if (target == null || target.color() != color) {
                moves.add(new Move(from, to));
            }
        }
    }

    private static void slideMoves(Position position, Square from, PieceColor color, int[][] steps, List<Move> moves) {
        for (int[] step : steps) {
            int file = from.file() + step[0];
            int rank = from.rank() + step[1];
            while (Square.inside(file, rank)) {
                Square to = new Square(file, rank);
                Piece target = position.get(to);
                if (target == null || target.color() != color) {
                    moves.add(new Move(from, to));
                }
                if (target != null) {
                    break;
                }
                file += step[0];
                rank += step[1];
            }
        }
    }

    private static void pawnMoves(Position position, Square from, PieceColor color, List<Move> moves) {
        int direction = Position.pawnDirection(color);
        int rank = from.rank() + direction;
        if (!Square.inside(from.file(), rank)) {
            return;
        }
        Square forward = new Square(from.file(), rank);
        if (position.get(forward) == null) {
            addPawnMove(from, forward, moves);
            if (from.rank() == Position.homeRank(color) + direction) {
                Square doubleForward = new Square(from.file(), rank + direction);
                if (position.get(doubleForward) == null) {
                    moves.add(new Move(from, doubleForward));
                }
            }
        }
        for (int fileStep = -1; fileStep <= 1; fileStep += 2) {
            int file = from.file() + fileStep;
            if (!Square.inside(file, rank)) {
                continue;
            }
            Square to = new Square(file, rank);
            Piece target = position.get(to);
            if (target != null && target.color() != color || to.equals(position.enPassant())) {
                addPawnMove(from, to, moves);
            }
        }
    }

    private static void addPawnMove(Square from, Square to, List<Move> moves) {
        if (to.rank() == 0 || to.rank() == Square.BOARD_SIZE - 1) {
            for (PieceType promotion : PROMOTIONS) {
                moves.add(new Move(from, to, promotion));
            }
        } else {
            moves.add(new Move(from, to));
        }
    }

    private static void castlingMoves(Position position, Square from, PieceColor color, List<Move> moves) {
        int rank = Position.homeRank(color);
        if (from.file() != 4 || from.rank() != rank || isAttacked(position, from, color.opposite())) {
            return;
        }
        if (position.canCastle(color, true) && canPass(position, color, rank, new int[]{5, 6}, new int[]{5, 6}, 7)) {
            moves.add(new Move(from, new Square(6, rank)));
        }
        if (position.canCastle(color, false) && canPass(position, color, rank, new int[]{1, 2, 3}, new int[]{2, 3}, 0)) {
            moves.add(new Move(from, new Square(2, rank)));
        }
    }

    private static boolean canPass(Position position, PieceColor color, int rank,
                                   int[] emptyFiles, int[] safeFiles, int rookFile) {
        Piece rook = position.get(new Square(rookFile, rank));
        if (rook == null || rook.color() != color || rook.type() != PieceType.ROOK) {
            return false;
        }
        for (int file : emptyFiles) {
            if (position.get(new Square(file, rank)) != null) {
                return false;
            }
        }
        for (int file : safeFiles) {
            if (isAttacked(position, new Square(file, rank), color.opposite())) {
                return false;
            }
        }
        return true;
    }
}
