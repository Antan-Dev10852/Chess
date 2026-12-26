package antan.cobblemonchess.client;

import antan.cobblemonchess.CobblemonChess;
import antan.cobblemonchess.config.ConfigManager;
import antan.cobblemonchess.network.BoardStatePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.Locale;

final class ChessHud {
    private static final ResourceLocation PANEL = CobblemonChess.id("textures/gui/hud.png");
    private static final int WIDTH = 140;
    private static final int HEIGHT = 56;

    private ChessHud() {
    }

    static void render(GuiGraphics graphics) {
        Minecraft client = Minecraft.getInstance();
        BoardStatePayload state = ClientMatch.state();
        if (!state.active() || client.options.hideGui) {
            return;
        }
        int x = graphics.guiWidth() - WIDTH - 4;
        int y = 4;
        graphics.blit(PANEL, x, y, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
        row(graphics, x, y + 6, 1, state.blackName());
        row(graphics, x, y + 20, 0, state.whiteName());
        Component status;
        if (state.over()) {
            status = Component.translatable("hud.cobblemonchess.over");
        } else if (state.drawOffered()) {
            status = Component.translatable("hud.cobblemonchess.draw_offered");
        } else if (state.undoOffered()) {
            status = Component.translatable("hud.cobblemonchess.undo_offered");
        } else if (ClientMatch.isMyTurn()) {
            status = Component.translatable("hud.cobblemonchess.your_turn");
        } else {
            status = Component.translatable("hud.cobblemonchess.turn." + (state.sideToMove() == 0 ? "white" : "black"));
        }
        graphics.drawCenteredString(client.font, status, x + WIDTH / 2, y + 40, 0xFFE9A0);
        int lineY = y + HEIGHT + 4;
        for (String line : state.history()) {
            graphics.drawString(client.font, line, x + 8, lineY, 0xD0D0D0);
            lineY += 10;
        }
    }

    private static void row(GuiGraphics graphics, int x, int y, int color, String name) {
        Minecraft client = Minecraft.getInstance();
        BoardStatePayload state = ClientMatch.state();
        int textColor = state.sideToMove() == color ? 0xFFFFFF : 0xA0A0A0;
        graphics.drawString(client.font, client.font.plainSubstrByWidth((color == 0 ? "○ " : "● ") + name, 90),
                x + 8, y, textColor);
        if (state.clock() && ConfigManager.client().showClock) {
            long seconds = (ClientMatch.remainingMillis(color) + 999L) / 1000L;
            String time = String.format(Locale.ROOT, "%d:%02d", seconds / 60L, seconds % 60L);
            graphics.drawString(client.font, time, x + WIDTH - 8 - client.font.width(time), y, textColor);
        }
    }
}
