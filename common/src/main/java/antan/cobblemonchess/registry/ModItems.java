package antan.cobblemonchess.registry;

import antan.cobblemonchess.CobblemonChess;
import antan.cobblemonchess.item.ChessSetItem;
import antan.cobblemonchess.item.ChessSetType;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;

public final class ModItems {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(CobblemonChess.MOD_ID, Registries.ITEM);

    public static final List<RegistrySupplier<Item>> CHESS_SETS = registerSets();

    public static final RegistrySupplier<Item> CHESS_SET = CHESS_SETS.getFirst();

    public static final RegistrySupplier<Item> ARROW_WHITE = ITEMS.register("arrow_white",
            () -> new Item(new Item.Properties()));

    public static final RegistrySupplier<Item> ARROW_BLACK = ITEMS.register("arrow_black",
            () -> new Item(new Item.Properties()));

    private ModItems() {
    }

    private static List<RegistrySupplier<Item>> registerSets() {
        List<RegistrySupplier<Item>> sets = new ArrayList<>();
        for (ChessSetType type : ChessSetType.ALL) {
            sets.add(ITEMS.register(type.itemName(), () -> new ChessSetItem(new Item.Properties().stacksTo(1), type)));
        }
        return List.copyOf(sets);
    }

    public static void register() {
        ITEMS.register();
    }
}
