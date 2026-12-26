package antan.cobblemonchess.match;

import antan.cobblemonchess.chess.ChessClock;
import antan.cobblemonchess.config.ServerConfig;

public record ClockPreset(boolean timed, int initialSeconds, int incrementSeconds) {
    public static ClockPreset resolve(String id, ServerConfig config) {
        return switch (id) {
            case "untimed" -> new ClockPreset(false, 0, 0);
            case "bullet" -> new ClockPreset(true, 60, 0);
            case "blitz" -> new ClockPreset(true, 180, 2);
            case "rapid" -> new ClockPreset(true, 600, 5);
            case "classical" -> new ClockPreset(true, 1800, 10);
            default -> new ClockPreset(config.clock.enabled, config.clock.initialSeconds, config.clock.incrementSeconds);
        };
    }

    public ChessClock create() {
        return timed ? new ChessClock(initialSeconds, incrementSeconds) : null;
    }
}
