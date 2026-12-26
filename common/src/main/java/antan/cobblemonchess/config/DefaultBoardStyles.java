package antan.cobblemonchess.config;

import java.util.LinkedHashMap;
import java.util.Map;

public final class DefaultBoardStyles {
    public static final String DEFAULT = "classic";
    private static final Map<String, String[]> DEFINITIONS = definitions();

    private DefaultBoardStyles() {
    }

    public static Iterable<String> names() {
        return DEFINITIONS.keySet();
    }

    public static BoardStyle create(String name) {
        String[] blocks = DEFINITIONS.getOrDefault(name, DEFINITIONS.get(DEFAULT));
        return new BoardStyle("minecraft:" + blocks[0], "minecraft:" + blocks[1], "minecraft:" + blocks[2],
                "minecraft:" + blocks[3], blocks[4].isEmpty() ? "" : "minecraft:" + blocks[4]);
    }

    public static String ambient(String name) {
        String[] blocks = DEFINITIONS.get(name);
        return blocks == null || blocks[4].isEmpty() ? "" : "minecraft:" + blocks[4];
    }

    private static Map<String, String[]> definitions() {
        Map<String, String[]> map = new LinkedHashMap<>();
        map.put("classic", new String[]{"smooth_sandstone", "dark_oak_planks", "polished_blackstone", "lantern", ""});
        map.put("marble", new String[]{"smooth_quartz", "polished_blackstone", "chiseled_quartz_block", "sea_lantern", ""});
        map.put("nether", new String[]{"crimson_planks", "blackstone", "gilded_blackstone", "shroomlight", "ambient.crimson_forest.mood"});
        map.put("end", new String[]{"end_stone_bricks", "purpur_block", "obsidian", "end_rod", "block.beacon.ambient"});
        map.put("ice", new String[]{"snow_block", "blue_ice", "packed_ice", "sea_lantern", "entity.snow_golem.ambient"});
        map.put("forest", new String[]{"moss_block", "podzol", "oak_log", "lantern", "entity.bee.loop"});
        map.put("desert", new String[]{"cut_sandstone", "red_sandstone", "chiseled_sandstone", "lantern", "entity.camel.ambient"});
        map.put("ocean", new String[]{"prismarine", "dark_prismarine", "sea_lantern", "sea_lantern", "ambient.underwater.loop.additions"});
        map.put("deepslate", new String[]{"polished_andesite", "deepslate_tiles", "chiseled_deepslate", "soul_lantern", "ambient.cave"});
        map.put("candy", new String[]{"pink_concrete", "magenta_concrete", "white_concrete", "glowstone", "block.amethyst_block.chime"});
        return map;
    }
}
