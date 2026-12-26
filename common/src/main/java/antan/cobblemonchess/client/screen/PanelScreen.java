package antan.cobblemonchess.client.screen;

import antan.cobblemonchess.CobblemonChess;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

abstract class PanelScreen extends Screen {
    protected static final int PANEL_WIDTH = 176;
    protected static final int PANEL_HEIGHT = 150;
    private static final ResourceLocation PANEL = CobblemonChess.id("textures/gui/panel.png");

    protected PanelScreen(Component title) {
        super(title);
    }

    protected int left() {
        return (width - PANEL_WIDTH) / 2;
    }

    protected int top() {
        return (height - PANEL_HEIGHT) / 2;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(PANEL, left(), top(), 0, 0, PANEL_WIDTH, PANEL_HEIGHT, PANEL_WIDTH, PANEL_HEIGHT);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, top() + 10, 0xFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
