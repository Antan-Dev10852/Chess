package antan.cobblemonchess.chess;

import java.util.Optional;

public final class Position {
    private static final PieceType[] BACK_RANK = {
            PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
            PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK
    };

    private final Piece[] board;
    private PieceColor sideToMove;
    private int castlingRights;
    private Square enPassant;
    private int halfmoveClock;

    private Position() {
        board = new Piece[Square.COUNT];
        sideToMove = PieceColor.WHITE;
    }

    private Position(Position other) {
        board = other.board.clone();
        sideToMove = other.sideToMove;
        castlingRights = other.castlingRights;
        enPassant = other.enPassant;
        halfmoveClock = other.halfmoveClock;
    }

    public static Position initial() {
        Position position = new Position();
        for (int file = 0; file < Square.BOARD_SIZE; file++) {
            position.put(new Square(file, 0), new Piece(PieceColor.WHITE, BACK_RANK[file]));
            position.put(new Square(file, 1), new Piece(PieceColor.WHITE, PieceType.PAWN));
            position.put(new Square(file, 6), new Piece(PieceColor.BLACK, PieceType.PAWN));
            position.put(new Square(file, 7), new Piece(PieceColor.BLACK, BACK_RANK[file]));
        }
        position.castlingRights = 0b1111;
        return position;
    }

    public static int homeRank(PieceColor color) {
        return color == PieceColor.WHITE ? 0 : 7;
    }

    public static int pawnDirection(PieceColor color) {
        return color == PieceColor.WHITE ? 1 : -1;
    }

    private static int castlingBit(PieceColor color, boolean kingSide) {
        return 1 << (color.ordinal() * 2 + (kingSide ? 0 : 1));
    }

    public Optional<Piece> pieceAt(Square square) {
        return Optional.ofNullable(board[square.index()]);
    }

    Piece get(Square square) {
        return board[square.index()];
    }

    private void put(Square square, Piece piece) {
        board[square.index()] = piece;
    }

    public PieceColor sideToMove() {
        return sideToMove;
    }

    public Square enPassant() {
        return enPassant;
    }

    public int halfmoveClock() {
        return halfmoveClock;
    }

    public boolean canCastle(PieceColor color, boolean kingSide) {
        return (castlingRights & castlingBit(color, kingSide)) != 0;
    }

    public Square kingSquare(PieceColor color) {
        for (int index = 0; index < Square.COUNT; index++) {
            Piece piece = board[index];
            if (piece != null && piece.type() == PieceType.KING && piece.color() == color) {
                return Square.of(index);
            }
        }
        throw new IllegalStateException("No king for " + color);
    }

    Position apply(Move move) {
        Position next = new Position(this);
        Piece piece = get(move.from());
        boolean pawn = piece.type() == PieceType.PAWN;
        boolean capture = get(move.to()) != null;

        if (pawn && move.to().equals(enPassant)) {
            next.put(new Square(move.to().file(), move.from().rank()), null);
            capture = true;
        }

        next.put(move.from(), null);
        next.put(move.to(), move.promotion() == null ? piece : new Piece(piece.color(), move.promotion()));

        if (piece.type() == PieceType.KING && Math.abs(move.to().file() - move.from().file()) == 2) {
            Square rookFrom = castlingRookFrom(move);
            next.put(castlingRookTo(move), next.get(rookFrom));
            next.put(rookFrom, null);
        }

        next.revokeCastling(move.from());
        next.revokeCastling(move.to());

        next.enPassant = pawn && Math.abs(move.to().rank() - move.from().rank()) == 2
                ? new Square(move.from().file(), (move.from().rank() + move.to().rank()) / 2)
                : null;
        next.halfmoveClock = pawn || capture ? 0 : halfmoveClock + 1;
        next.sideToMove = sideToMove.opposite();
        return next;
    }

    static Square castlingRookFrom(Move move) {
        return new Square(move.to().file() > move.from().file() ? 7 : 0, move.from().rank());
    }

    static Square castlingRookTo(Move move) {
        return new Square((move.from().file() + move.to().file()) / 2, move.from().rank());
    }

    private void revokeCastling(Square square) {
        for (PieceColor color : PieceColor.values()) {
            if (square.rank() != homeRank(color)) {
                continue;
            }
            if (square.file() == 4 || square.file() == 7) {
                castlingRights &= ~castlingBit(color, true);
            }
            if (square.file() == 4 || square.file() == 0) {
                castlingRights &= ~castlingBit(color, false);
            }
        }
    }

    String repetitionKey(boolean enPassantAvailable) {
        StringBuilder key = new StringBuilder(Square.COUNT + 8);
        for (Piece piece : board) {
            key.append(piece == null ? '.' : (char) ('A' + piece.color().ordinal() * 6 + piece.type().ordinal()));
        }
        key.append(sideToMove.ordinal()).append(':').append(castlingRights).append(':');
        if (enPassantAvailable) {
            key.append(enPassant.index());
        }
        return key.toString();
    }
}
