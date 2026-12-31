package antan.cobblemonchess.client.screen;

import antan.cobblemonchess.CobblemonChess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

final class TexturedButton extends Button {
    private final ResourceLocation normal;
    private final ResourceLocation hovered;
    private final ResourceLocation icon;

    private TexturedButton(int x, int y, int width, int height, Component message, OnPress onPress,
                           String texture, ResourceLocation icon) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.normal = CobblemonChess.id("textures/gui/" + texture + ".png");
        this.hovered = CobblemonChess.id("textures/gui/" + texture + "_hover.png");
        this.icon = icon;
    }

    static TexturedButton wide(int x, int y, Component message, OnPress onPress) {
        return new TexturedButton(x, y, 120, 20, message, onPress, "button", null);
    }

    static TexturedButton piece(int x, int y, Component message, String piece, OnPress onPress) {
        return new TexturedButton(x, y, 32, 32, message, onPress, "tile",
                CobblemonChess.id("textures/gui/piece_" + piece + ".png"));
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        ResourceLocation texture = active && isHoveredOrFocused() ? hovered : normal;
        graphics.blit(texture, getX(), getY(), 0, 0, width, height, width, height);
        if (icon == null) {
            graphics.drawCenteredString(Minecraft.getInstance().font, getMessage(),
                    getX() + width / 2, getY() + (height - 8) / 2, active ? 0xFFFFFF : 0x707070);
        } else {
            graphics.blit(icon, getX() + 4, getY() + 4, 0, 0, 24, 24, 24, 24);
        }
    }
}
