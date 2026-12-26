package antan.cobblemonchess.neoforge.client;

import antan.cobblemonchess.CobblemonChess;
import antan.cobblemonchess.client.CobblemonChessClient;
import antan.cobblemonchess.client.HighlightRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = CobblemonChess.MOD_ID, dist = Dist.CLIENT)
public final class CobblemonChessNeoForgeClient {
    public CobblemonChessNeoForgeClient() {
        CobblemonChessClient.init();
        NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.class, event -> {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
                HighlightRenderer.render(event.getPoseStack(), event.getCamera());
            }
        });
    }
}
