package antan.cobblemonchess.client.screen;

import antan.cobblemonchess.CobblemonChess;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.function.BooleanSupplier;

final class TileButton extends Button {
    static final int SIZE = 24;
    private static final ResourceLocation NORMAL = CobblemonChess.id("textures/gui/tile_small.png");
    private static final ResourceLocation HOVER = CobblemonChess.id("textures/gui/tile_small_hover.png");

    private final Painter painter;
    private final BooleanSupplier selected;

    TileButton(int x, int y, Component message, OnPress onPress, Painter painter, BooleanSupplier selected) {
        super(x, y, SIZE, SIZE, message, onPress, DEFAULT_NARRATION);
        this.painter = painter;
        this.selected = selected;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        ResourceLocation texture = selected.getAsBoolean() || isHoveredOrFocused() ? HOVER : NORMAL;
        graphics.blit(texture, getX(), getY(), 0, 0, SIZE, SIZE, SIZE, SIZE);
        painter.paint(graphics, getX(), getY());
    }

    @FunctionalInterface
    interface Painter {
        void paint(GuiGraphics graphics, int x, int y);
    }
}
