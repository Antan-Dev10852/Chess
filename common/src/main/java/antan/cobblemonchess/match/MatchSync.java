package antan.cobblemonchess.match;

import antan.cobblemonchess.arena.ArenaBoard;
import antan.cobblemonchess.chess.ChessClock;
import antan.cobblemonchess.chess.MoveResult;
import antan.cobblemonchess.chess.Piece;
import antan.cobblemonchess.chess.PieceColor;
import antan.cobblemonchess.chess.Position;
import antan.cobblemonchess.chess.Square;
import antan.cobblemonchess.network.BoardStatePayload;
import antan.cobblemonchess.network.ChessNetworking;
import antan.cobblemonchess.network.MoveData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

final class MatchSync {
    private static final int HISTORY_LINES = 8;

    private MatchSync() {
    }

    static void send(MinecraftServer server, Match match, ArenaBoard board) {
        for (PieceColor color : PieceColor.values()) {
            send(server, match, board, match.player(color), color.ordinal());
        }
        for (UUID spectator : match.spectators()) {
            send(server, match, board, spectator, BoardStatePayload.ROLE_SPECTATOR);
        }
    }

    private static List<String> recentMoves(List<MoveResult> history) {
        List<String> lines = new ArrayList<>();
        for (int ply = Math.max(0, history.size() - HISTORY_LINES); ply < history.size(); ply++) {
            MoveResult result = history.get(ply);
            StringBuilder text = new StringBuilder();
            text.append(ply / 2 + 1).append(ply % 2 == 0 ? ". " : "... ");
            text.append(result.move().from().notation()).append(result.isCapture() ? "x" : "-")
                    .append(result.move().to().notation());
            if (result.move().promotion() != null) {
                text.append("=").append(result.move().promotion().name().charAt(0));
            }
            if (result.check()) {
                text.append("+");
            }
            lines.add(text.toString());
        }
        return lines;
    }

    private static void send(MinecraftServer server, Match match, ArenaBoard board, UUID playerId, int role) {
        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (player == null) {
            return;
        }
        Position position = match.game().position();
        byte[] pieces = new byte[Square.COUNT];
        for (int index = 0; index < Square.COUNT; index++) {
            Piece piece = position.pieceAt(Square.of(index)).orElse(null);
            if (piece != null) {
                pieces[index] = (byte) (1 + piece.color().ordinal() * 6 + piece.type().ordinal());
            }
        }
        List<MoveData> moves = new ArrayList<>();
        if (role == position.sideToMove().ordinal()) {
            for (int index = 0; index < Square.COUNT; index++) {
                match.game().legalMoves(Square.of(index)).forEach(move -> moves.add(new MoveData(move.from().index(),
                        move.to().index(), move.promotion() == null ? -1 : move.promotion().ordinal())));
            }
        }
        List<MoveResult> history = match.game().history();
        MoveResult last = history.isEmpty() ? null : history.getLast();
        boolean offered = role != BoardStatePayload.ROLE_SPECTATOR
                && match.game().drawOffer().map(offer -> offer.ordinal() != role).orElse(false);
        ChessClock clock = match.clock().orElse(null);
        ChessNetworking.send(player, new BoardStatePayload(true, role, board.origin(), board.squareSize(), pieces,
                position.sideToMove().ordinal(), clock != null,
                clock == null ? 0L : clock.remainingMillis(PieceColor.WHITE),
                clock == null ? 0L : clock.remainingMillis(PieceColor.BLACK),
                match.name(PieceColor.WHITE), match.name(PieceColor.BLACK),
                moves, last == null ? -1 : last.move().from().index(), last == null ? -1 : last.move().to().index(),
                offered, match.game().isOver(), recentMoves(history),
                role != BoardStatePayload.ROLE_SPECTATOR
                        && match.game().undoOffer().map(offer -> offer.ordinal() != role).orElse(false)));
    }
}
