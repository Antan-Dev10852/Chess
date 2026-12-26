package antan.cobblemonchess.piece;

import antan.cobblemonchess.CobblemonChess;
import antan.cobblemonchess.chess.PieceColor;
import antan.cobblemonchess.chess.PieceType;
import antan.cobblemonchess.config.ConfigManager;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.pokemon.Species;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class PieceSpeciesResolver {
    private static final Set<String> REPORT = new LinkedHashSet<>();

    private PieceSpeciesResolver() {
    }

    public static List<String> report() {
        return List.copyOf(REPORT);
    }

    public static void clearReport() {
        REPORT.clear();
    }

    public static Optional<Species> find(PieceAppearance appearance) {
        return Optional.ofNullable(ResourceLocation.tryParse(appearance.species))
                .map(PokemonSpecies::getByIdentifier)
                .filter(Species::getImplemented);
    }

    public static int repairAll() {
        int repaired = 0;
        for (Map.Entry<String, PieceSet> entry : ConfigManager.pieceSets().sets.entrySet()) {
            repaired += repair(entry.getValue(), StandardPieceSet.create(entry.getKey()));
        }
        return repaired;
    }

    private static int repair(PieceSet set, PieceSet standard) {
        int repaired = 0;
        for (PieceColor color : PieceColor.values()) {
            for (PieceType type : PieceType.values()) {
                PieceAppearance appearance = set.side(color).get(type);
                if (find(appearance).isEmpty()) {
                    String fallback = standard.side(color).get(type).species;
                    if (find(new PieceAppearance(fallback, 1.0F)).isEmpty()) {
                        fallback = StandardPieceSet.create().side(color).get(type).species;
                    }
                    CobblemonChess.LOGGER.warn("Species {} for {} {} is unavailable, using {}", appearance.species, color, type, fallback);
                    REPORT.add(appearance.species + " -> " + fallback + " (" + color + " " + type + ")");
                    appearance.species = fallback;
                    repaired++;
                }
            }
        }
        return repaired;
    }
}
