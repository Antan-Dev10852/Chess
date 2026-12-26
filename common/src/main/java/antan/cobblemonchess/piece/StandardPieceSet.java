package antan.cobblemonchess.piece;

import java.util.LinkedHashMap;
import java.util.Map;

public final class StandardPieceSet {
    public static final String DEFAULT = "kanto_standard";
    private static final Map<String, Float> SCALES = Map.of(
            "dragapult", 0.6F, "baxcalibur", 0.5F, "goodra", 0.6F, "kommoo", 0.6F, "salamence", 0.6F,
            "garchomp", 0.7F, "hydreigon", 0.7F, "feraligatr", 0.7F, "torterra", 0.6F, "samurott", 0.7F);
    private static final Map<String, String[]> DEFINITIONS = definitions();

    private StandardPieceSet() {
    }

    public static Iterable<String> names() {
        return DEFINITIONS.keySet();
    }

    private static final Map<String, String> TRAILS = Map.of(
            "kanto", "minecraft:flame", "johto", "minecraft:note", "hoenn", "minecraft:splash",
            "sinnoh", "minecraft:snowflake", "unova", "minecraft:electric_spark",
            "kalos", "minecraft:cherry_leaves", "alola", "minecraft:glow",
            "galar", "minecraft:crit", "paldea", "minecraft:enchant");

    public static String trail(String setName) {
        int split = setName.indexOf('_');
        return TRAILS.get(split < 0 ? setName : setName.substring(0, split));
    }

    public static PieceSet create() {
        return create(DEFAULT);
    }

    public static PieceSet create(String name) {
        String[] species = DEFINITIONS.getOrDefault(name, DEFINITIONS.get(DEFAULT));
        PieceSet set = new PieceSet();
        set.white = side(species);
        set.black = side(species);
        return set;
    }

    private static Map<String, String[]> definitions() {
        Map<String, String[]> map = new LinkedHashMap<>();
        entry(map, "kanto_standard", "eevee", "flareon", "jolteon", "vaporeon", "nidoqueen", "nidoking");
        entry(map, "johto_standard", "togepi", "umbreon", "espeon", "typhlosion", "meganium", "feraligatr");
        entry(map, "hoenn_standard", "zigzagoon", "blaziken", "gardevoir", "swampert", "milotic", "salamence");
        entry(map, "sinnoh_standard", "shinx", "infernape", "lucario", "torterra", "togekiss", "garchomp");
        entry(map, "unova_standard", "lillipup", "emboar", "chandelure", "samurott", "serperior", "hydreigon");
        entry(map, "kalos_standard", "fletchling", "chesnaught", "delphox", "greninja", "sylveon", "goodra");
        entry(map, "alola_standard", "rockruff", "incineroar", "lycanroc", "decidueye", "primarina", "kommoo");
        entry(map, "galar_standard", "wooloo", "cinderace", "inteleon", "rillaboom", "grimmsnarl", "dragapult");
        entry(map, "paldea_standard", "fidough", "skeledirge", "meowscarada", "quaquaval", "tinkaton", "baxcalibur");
        return map;
    }

    private static void entry(Map<String, String[]> map, String name, String... species) {
        map.put(name, species);
    }

    private static SidePieces side(String[] species) {
        SidePieces side = new SidePieces();
        side.pawn = appearance(species[0], 0.8F);
        side.knight = appearance(species[1], 0.7F);
        side.bishop = appearance(species[2], 0.7F);
        side.rook = appearance(species[3], 0.7F);
        side.queen = appearance(species[4], 0.8F);
        side.king = appearance(species[5], 0.8F);
        return side;
    }

    private static PieceAppearance appearance(String species, float scale) {
        return new PieceAppearance("cobblemon:" + species, SCALES.getOrDefault(species, scale));
    }
}
