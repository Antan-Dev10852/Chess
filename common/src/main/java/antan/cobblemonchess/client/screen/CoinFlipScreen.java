package antan.cobblemonchess.client.screen;

import antan.cobblemonchess.CobblemonChess;
import antan.cobblemonchess.client.ClientMatch;
import antan.cobblemonchess.network.CoinFlipPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class CoinFlipScreen extends PanelScreen {
    private static final int SPIN_TICKS = 40;
    private static final int CLOSE_TICKS = 100;
    private static final int COIN_SIZE = 32;
    private static final int WHITE_FULL = 0;
    private static final int BLACK_FULL = 4;
    private static final ResourceLocation[] FRAMES = {
            frame("white_full"), frame("white_mid"), frame("edge"), frame("black_mid"),
            frame("black_full"), frame("black_mid"), frame("edge"), frame("white_mid")
    };

    private final CoinFlipPayload flip;
    private int ticks;
    private int nextFlip;
    private int frame;

    public CoinFlipScreen(CoinFlipPayload flip) {
        super(Component.translatable("screen.cobblemonchess.coin.title"));
        this.flip = flip;
    }

    private static ResourceLocation frame(String name) {
        return CobblemonChess.id("textures/gui/coin_" + name + ".png");
    }

    @Override
    public void tick() {
        ticks++;
        if (ticks < SPIN_TICKS) {
            if (ticks >= nextFlip) {
                frame = (frame + 1) % FRAMES.length;
                nextFlip = ticks + 1 + ticks / 8;
            }
        } else {
            frame = flip.challengerWhite() ? WHITE_FULL : BLACK_FULL;
        }
        if (ticks > CLOSE_TICKS || ClientMatch.state().active()) {
            onClose();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.blit(FRAMES[frame], width / 2 - COIN_SIZE / 2, top() + 48, 0, 0, COIN_SIZE, COIN_SIZE,
                COIN_SIZE, COIN_SIZE);
        if (ticks >= SPIN_TICKS) {
            graphics.drawCenteredString(font, Component.translatable("screen.cobblemonchess.coin.white",
                    flip.whiteName()), width / 2, top() + 96, 0xFFFFFF);
            graphics.drawCenteredString(font, Component.translatable("screen.cobblemonchess.coin.black",
                    flip.blackName()), width / 2, top() + 110, 0xA8A8B8);
        }
    }
}
