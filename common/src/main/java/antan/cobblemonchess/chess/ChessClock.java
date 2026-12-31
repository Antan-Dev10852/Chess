package antan.cobblemonchess.chess;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.Map;

public final class ChessClock {
    private final long incrementMillis;
    private final Map<PieceColor, Long> remaining = new EnumMap<>(PieceColor.class);
    private final Deque<Map<PieceColor, Long>> turns = new ArrayDeque<>();
    private PieceColor running = PieceColor.WHITE;

    public ChessClock(int initialSeconds, int incrementSeconds) {
        incrementMillis = incrementSeconds * 1000L;
        for (PieceColor color : PieceColor.values()) {
            remaining.put(color, initialSeconds * 1000L);
        }
        turns.push(new EnumMap<>(remaining));
    }

    public void advance(long elapsedMillis) {
        remaining.computeIfPresent(running, (color, time) -> Math.max(0L, time - elapsedMillis));
    }

    public void press() {
        remaining.merge(running, incrementMillis, Long::sum);
        running = running.opposite();
        turns.push(new EnumMap<>(remaining));
    }

    public long remainingMillis(PieceColor color) {
        return remaining.get(color);
    }

    public void revert(int plies) {
        int count = Math.min(plies, turns.size() - 1);
        for (int step = 0; step < count; step++) {
            turns.pop();
        }
        remaining.putAll(turns.element());
        if (count % 2 != 0) {
            running = running.opposite();
        }
    }

    public PieceColor running() {
        return running;
    }

    public boolean isExpired() {
        return remaining.get(running) <= 0L;
    }
}
