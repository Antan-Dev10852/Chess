package antan.cobblemonchess.chess;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ChessGame {
    private final boolean automaticDrawClaims;
    private final Map<String, Integer> repetitions = new HashMap<>();
    private final List<MoveResult> history = new ArrayList<>();
    private final List<Position> before = new ArrayList<>();
    private final List<String> keys = new ArrayList<>();
    private Position position = Position.initial();
    private GameResult result;
    private PieceColor drawOffer;
    private PieceColor undoOffer;

    public ChessGame(boolean automaticDrawClaims) {
        this.automaticDrawClaims = automaticDrawClaims;
        recordPosition();
    }

    public Position position() {
        return position;
    }

    public Optional<GameResult> result() {
        return Optional.ofNullable(result);
    }

    public boolean isOver() {
        return result != null;
    }

    public List<MoveResult> history() {
        return List.copyOf(history);
    }

    public Optional<PieceColor> drawOffer() {
        return Optional.ofNullable(drawOffer);
    }

    public Optional<PieceColor> undoOffer() {
        return Optional.ofNullable(undoOffer);
    }

    public int undoCount(PieceColor requester) {
        if (isOver() || history.isEmpty()) {
            return 0;
        }
        if (history.getLast().piece().color() == requester) {
            return 1;
        }
        return history.size() >= 2 ? 2 : 0;
    }

    public boolean offerUndo(PieceColor color) {
        if (undoCount(color) == 0 || undoOffer != null) {
            return false;
        }
        undoOffer = color;
        return true;
    }

    public void declineUndo(PieceColor color) {
        if (undoOffer == color.opposite()) {
            undoOffer = null;
        }
    }

    public int acceptUndo(PieceColor color) {
        if (undoOffer == null || undoOffer == color) {
            return 0;
        }
        int count = undoCount(undoOffer);
        undoOffer = null;
        for (int step = 0; step < count; step++) {
            position = before.removeLast();
            String key = keys.removeLast();
            repetitions.computeIfPresent(key, (ignored, value) -> value > 1 ? value - 1 : null);
            history.removeLast();
        }
        drawOffer = null;
        return count;
    }

    public List<Move> legalMoves(Square from) {
        return isOver() ? List.of() : MoveGenerator.legalMoves(position, from);
    }

    public Optional<MoveResult> play(Move move) {
        if (!legalMoves(move.from()).contains(move)) {
            return Optional.empty();
        }
        Piece piece = position.get(move.from());
        Square capturedSquare = move.to();
        if (piece.type() == PieceType.PAWN && move.to().equals(position.enPassant())) {
            capturedSquare = new Square(move.to().file(), move.from().rank());
        }
        Piece captured = position.get(capturedSquare);
        boolean castling = piece.type() == PieceType.KING && Math.abs(move.to().file() - move.from().file()) == 2;
        Square rookFrom = castling ? Position.castlingRookFrom(move) : null;
        Square rookTo = castling ? Position.castlingRookTo(move) : null;

        before.add(position);
        position = position.apply(move);
        undoOffer = null;
        if (drawOffer != null && drawOffer != piece.color()) {
            drawOffer = null;
        }

        MoveResult moveResult = new MoveResult(move, piece, captured, captured == null ? null : capturedSquare,
                rookFrom, rookTo, MoveGenerator.isInCheck(position, position.sideToMove()));
        history.add(moveResult);
        String key = currentKey();
        keys.add(key);
        evaluate(repetitions.merge(key, 1, Integer::sum));
        return Optional.of(moveResult);
    }

    public void resign(PieceColor color) {
        finish(GameResult.win(GameEndReason.RESIGNATION, color.opposite()));
    }

    public void abandon(PieceColor color) {
        finish(GameResult.win(GameEndReason.ABANDONMENT, color.opposite()));
    }

    public void timeout(PieceColor color) {
        PieceColor opponent = color.opposite();
        finish(canStillWin(opponent)
                ? GameResult.win(GameEndReason.TIMEOUT, opponent)
                : GameResult.draw(GameEndReason.TIMEOUT_INSUFFICIENT_MATERIAL));
    }

    public void offerDraw(PieceColor color) {
        if (isOver()) {
            return;
        }
        if (drawOffer == color.opposite()) {
            finish(GameResult.draw(GameEndReason.AGREEMENT));
        } else {
            drawOffer = color;
        }
    }

    public void declineDraw(PieceColor color) {
        if (drawOffer == color.opposite()) {
            drawOffer = null;
        }
    }

    public boolean claimDraw(PieceColor color) {
        if (isOver() || color != position.sideToMove()) {
            return false;
        }
        if (repetitions.getOrDefault(currentKey(), 0) >= 3) {
            finish(GameResult.draw(GameEndReason.THREEFOLD_REPETITION));
        } else if (position.halfmoveClock() >= 100) {
            finish(GameResult.draw(GameEndReason.FIFTY_MOVES));
        }
        return isOver();
    }

    private void finish(GameResult value) {
        if (result == null) {
            result = value;
            drawOffer = null;
        }
    }

    private String currentKey() {
        Square target = position.enPassant();
        boolean enPassantAvailable = target != null && MoveGenerator.legalMoves(position).stream()
                .anyMatch(move -> move.to().equals(target)
                        && position.get(move.from()).type() == PieceType.PAWN);
        return position.repetitionKey(enPassantAvailable);
    }

    private int recordPosition() {
        return repetitions.merge(currentKey(), 1, Integer::sum);
    }

    private void evaluate(int occurrences) {
        PieceColor toMove = position.sideToMove();
        if (MoveGenerator.legalMoves(position).isEmpty()) {
            finish(MoveGenerator.isInCheck(position, toMove)
                    ? GameResult.win(GameEndReason.CHECKMATE, toMove.opposite())
                    : GameResult.draw(GameEndReason.STALEMATE));
        } else if (isDeadPosition()) {
            finish(GameResult.draw(GameEndReason.INSUFFICIENT_MATERIAL));
        } else if (occurrences >= 5) {
            finish(GameResult.draw(GameEndReason.FIVEFOLD_REPETITION));
        } else if (position.halfmoveClock() >= 150) {
            finish(GameResult.draw(GameEndReason.SEVENTY_FIVE_MOVES));
        } else if (automaticDrawClaims && occurrences >= 3) {
            finish(GameResult.draw(GameEndReason.THREEFOLD_REPETITION));
        } else if (automaticDrawClaims && position.halfmoveClock() >= 100) {
            finish(GameResult.draw(GameEndReason.FIFTY_MOVES));
        }
    }

    private boolean isDeadPosition() {
        int knights = 0;
        int lightBishops = 0;
        int darkBishops = 0;
        for (int index = 0; index < Square.COUNT; index++) {
            Square square = Square.of(index);
            Piece piece = position.get(square);
            if (piece == null) {
                continue;
            }
            switch (piece.type()) {
                case KING -> {
                }
                case KNIGHT -> knights++;
                case BISHOP -> {
                    if (square.isLight()) {
                        lightBishops++;
                    } else {
                        darkBishops++;
                    }
                }
                case PAWN, ROOK, QUEEN -> {
                    return false;
                }
            }
        }
        int bishops = lightBishops + darkBishops;
        return knights + bishops <= 1 || knights == 0 && (lightBishops == 0 || darkBishops == 0);
    }

    private boolean canStillWin(PieceColor color) {
        int ownMinors = 0;
        int opponentPieces = 0;
        for (int index = 0; index < Square.COUNT; index++) {
            Piece piece = position.get(Square.of(index));
            if (piece == null || piece.type() == PieceType.KING) {
                continue;
            }
            if (piece.color() != color) {
                opponentPieces++;
            } else if (piece.type() == PieceType.KNIGHT || piece.type() == PieceType.BISHOP) {
                ownMinors++;
            } else {
                return true;
            }
        }
        return ownMinors >= 2 || ownMinors == 1 && opponentPieces > 0;
    }
}
