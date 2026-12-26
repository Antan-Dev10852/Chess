package antan.cobblemonchess.network;

import java.util.List;

public final class ClockPresetIds {
    public static final String STANDARD = "standard";
    public static final List<String> ALL = List.of(STANDARD, "untimed", "bullet", "blitz", "rapid", "classical");

    private ClockPresetIds() {
    }

    public static String sanitize(String id) {
        return ALL.contains(id) ? id : STANDARD;
    }
}
