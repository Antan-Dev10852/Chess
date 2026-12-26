package antan.cobblemonchess.config;

import antan.cobblemonchess.CobblemonChess;

public final class ConfigValues {
    private ConfigValues() {
    }

    public static int clamp(String name, int value, int min, int max) {
        int result = Math.clamp(value, min, max);
        if (result != value) {
            CobblemonChess.LOGGER.warn("Config value {} = {} is outside {}..{}, using {}", name, value, min, max, result);
        }
        return result;
    }

    public static float clamp(String name, float value, float min, float max) {
        float result = Float.isFinite(value) ? Math.clamp(value, min, max) : min;
        if (result != value) {
            CobblemonChess.LOGGER.warn("Config value {} = {} is outside {}..{}, using {}", name, value, min, max, result);
        }
        return result;
    }
}
