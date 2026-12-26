package antan.cobblemonchess.client;

import antan.cobblemonchess.chess.Square;
import antan.cobblemonchess.network.BoardStatePayload;
import antan.cobblemonchess.network.MoveData;
import net.minecraft.Util;

import java.util.List;

public final class ClientMatch {
    private static BoardStatePayload state = BoardStatePayload.inactive();
    private static long receivedAt;
    private static int selected = -1;

    private ClientMatch() {
    }

    static void update(BoardStatePayload payload) {
        if (!payload.active() || payload.sideToMove() != state.sideToMove()) {
            selected = -1;
        }
        state = payload;
        receivedAt = Util.getMillis();
    }

    public static void reset() {
        update(BoardStatePayload.inactive());
    }

    public static BoardStatePayload state() {
        return state;
    }

    public static boolean isPlaying() {
        return state.active() && state.role() != BoardStatePayload.ROLE_SPECTATOR;
    }

    public static boolean isMyTurn() {
        return isPlaying() && !state.over() && state.role() == state.sideToMove();
    }

    public static int selected() {
        return selected;
    }

    static void select(int square) {
        selected = square;
    }

    public static List<MoveData> movesFrom(int square) {
        return state.legalMoves().stream().filter(move -> move.from() == square).toList();
    }

    public static boolean occupied(Square square) {
        return state.pieces()[square.index()] != 0;
    }

    public static long remainingMillis(int color) {
        long remaining = color == 0 ? state.whiteMillis() : state.blackMillis();
        if (!state.over() && state.sideToMove() == color) {
            remaining -= Util.getMillis() - receivedAt;
        }
        return Math.max(0L, remaining);
    }
}
