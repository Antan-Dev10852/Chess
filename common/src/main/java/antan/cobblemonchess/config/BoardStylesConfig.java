package antan.cobblemonchess.config;

import java.util.LinkedHashMap;
import java.util.Map;

public final class BoardStylesConfig implements ConfigSection {
    public Map<String, BoardStyle> styles = new LinkedHashMap<>();

    @Override
    public void validate() {
        if (styles == null) {
            styles = new LinkedHashMap<>();
        }
        styles.values().removeIf(style -> style == null);
        for (String name : DefaultBoardStyles.names()) {
            styles.computeIfAbsent(name, DefaultBoardStyles::create);
        }
        BoardStyle fallback = DefaultBoardStyles.create(DefaultBoardStyles.DEFAULT);
        for (BoardStyle style : styles.values()) {
            style.light = style.light == null ? fallback.light : style.light;
            style.dark = style.dark == null ? fallback.dark : style.dark;
            style.border = style.border == null ? fallback.border : style.border;
        }
    }
}
