package antan.cobblemonchess.client.screen;

import antan.cobblemonchess.config.ClientConfig;
import antan.cobblemonchess.config.ConfigManager;
import net.minecraft.network.chat.Component;

public final class ConfigScreen extends PanelScreen {
    private static final float VOLUME_STEP = 0.25F;

    public ConfigScreen() {
        super(Component.translatable("screen.cobblemonchess.config"));
    }

    @Override
    protected void init() {
        ClientConfig config = ConfigManager.client();
        int x = left() + (PANEL_WIDTH - 120) / 2;
        int y = top() + 32;
        addRenderableWidget(TexturedButton.wide(x, y, toggle("legal_moves", config.showLegalMoves), button -> {
            config.showLegalMoves = !config.showLegalMoves;
            rebuildWidgets();
        }));
        addRenderableWidget(TexturedButton.wide(x, y + 24, toggle("clock", config.showClock), button -> {
            config.showClock = !config.showClock;
            rebuildWidgets();
        }));
        addRenderableWidget(TexturedButton.wide(x, y + 48,
                Component.translatable("screen.cobblemonchess.config.volume", Math.round(config.effectsVolume * 100.0F)),
                button -> {
                    config.effectsVolume = config.effectsVolume >= 1.0F ? 0.0F
                            : Math.min(1.0F, config.effectsVolume + VOLUME_STEP);
                    rebuildWidgets();
                }));
        addRenderableWidget(TexturedButton.wide(x, y + 80,
                Component.translatable("screen.cobblemonchess.config.done"), button -> onClose()));
    }

    @Override
    public void removed() {
        ConfigManager.saveClient();
    }

    private static Component toggle(String key, boolean enabled) {
        return Component.translatable("screen.cobblemonchess.config." + key + (enabled ? ".on" : ".off"));
    }
}
