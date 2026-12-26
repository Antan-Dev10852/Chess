package antan.cobblemonchess.registry;

import antan.cobblemonchess.CobblemonChess;
import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class ModCreativeTabs {
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(CobblemonChess.MOD_ID, Registries.CREATIVE_MODE_TAB);

    public static final RegistrySupplier<CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeTabRegistry.create(builder -> builder
                    .title(Component.translatable("itemGroup.cobblemonchess"))
                    .icon(() -> new ItemStack(ModItems.CHESS_SET.get()))
                    .displayItems((parameters, output) -> ModItems.CHESS_SETS.forEach(item -> output.accept(item.get())))));

    private ModCreativeTabs() {
    }

    public static void register() {
        TABS.register();
    }
}
