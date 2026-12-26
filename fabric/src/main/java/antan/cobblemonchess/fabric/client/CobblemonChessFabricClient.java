package antan.cobblemonchess.fabric.client;

import antan.cobblemonchess.client.CobblemonChessClient;
import antan.cobblemonchess.client.HighlightRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;

public final class CobblemonChessFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        CobblemonChessClient.init();
        WorldRenderEvents.AFTER_ENTITIES.register(context ->
                HighlightRenderer.render(context.matrixStack(), context.camera()));
    }
}
