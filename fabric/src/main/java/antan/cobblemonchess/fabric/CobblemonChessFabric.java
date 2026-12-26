package antan.cobblemonchess.fabric;

import antan.cobblemonchess.CobblemonChess;
import net.fabricmc.api.ModInitializer;

public final class CobblemonChessFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        CobblemonChess.init();
    }
}
