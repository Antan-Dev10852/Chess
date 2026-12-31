package antan.cobblemonchess.client.screen;

import java.util.UUID;
import antan.cobblemonchess.CobblemonChess;
import antan.cobblemonchess.item.ChessSetType;
import antan.cobblemonchess.network.ChallengePayload;
import antan.cobblemonchess.network.ClockPresetIds;
import antan.cobblemonchess.network.ChallengeResponsePayload;
import antan.cobblemonchess.network.StyleInfo;
import antan.cobblemonchess.registry.ModItems;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class ChallengeScreen extends Screen {
    private static final ResourceLocation PANEL = CobblemonChess.id("textures/gui/challenge_panel.png");
    private static final int WIDTH = 256;
    private static final int HEIGHT = 214;
    private static final int PITCH = TileButton.SIZE + 2;
    private static final int COLUMNS = 5;

    private static final int PER_PAGE = COLUMNS * 2;
    private final ChallengePayload challenge;
    private int page;
    private String selectedStyle;
    private String selectedSet;
    private int presetIndex;
    private boolean shiny;

    public ChallengeScreen(ChallengePayload challenge) {
        super(Component.translatable("screen.cobblemonchess.challenge." + (challenge.setup() ? "setup_title" : "title"),
                challenge.opponentName()));
        this.challenge = challenge;
        this.selectedStyle = challenge.style();
        this.selectedSet = challenge.ownedSets().contains(challenge.heldSet()) ? challenge.heldSet()
                : challenge.ownedSets().isEmpty() ? "" : challenge.ownedSets().getFirst();
        this.presetIndex = Math.max(0, ClockPresetIds.ALL.indexOf(challenge.preset()));
        this.shiny = challenge.shiny();
        for (int index = 0; index < challenge.styles().size(); index++) {
            if (challenge.styles().get(index).id().equals(selectedStyle)) {
                page = index / PER_PAGE;
            }
        }
    }

    public UUID opponent() {
        return challenge.opponent();
    }

    private int left() {
        return (width - WIDTH) / 2;
    }

    private int top() {
        return (height - HEIGHT) / 2;
    }

    @Override
    protected void init() {
        List<StyleInfo> styles = challenge.styles();
        int gridLeft = left() + (WIDTH - COLUMNS * PITCH + 2) / 2;
        for (int index = page * PER_PAGE; index < Math.min(styles.size(), (page + 1) * PER_PAGE); index++) {
            StyleInfo style = styles.get(index);
            Component name = styleName(style.id());
            TileButton button = new TileButton(gridLeft + index % COLUMNS * PITCH, top() + 38 + index % PER_PAGE / COLUMNS * PITCH,
                    name, pressed -> selectedStyle = style.id(),
                    (graphics, x, y) -> paintBoard(graphics, x, y, style), () -> style.id().equals(selectedStyle));
            button.setTooltip(Tooltip.create(name));
            button.active = challenge.setup();
            addRenderableWidget(button);
        }
        if (styles.size() > PER_PAGE) {
            addRenderableWidget(new TileButton(left() + WIDTH - TileButton.SIZE - 6, top() + 50,
                    Component.translatable("screen.cobblemonchess.challenge.next_page"), pressed -> {
                        page = (page + 1) % ((styles.size() + PER_PAGE - 1) / PER_PAGE);
                        rebuildWidgets();
                    }, (graphics, x, y) -> graphics.drawCenteredString(font, ">", x + 12, y + 8, 0xFFFFFF),
                    () -> false));
        }
        List<String> sets = challenge.ownedSets();
        int setsLeft = left() + (WIDTH - (sets.size() * PITCH - 2)) / 2;
        for (int index = 0; index < sets.size(); index++) {
            String id = sets.get(index);
            ItemStack stack = stackOf(id);
            TileButton button = new TileButton(setsLeft + index * PITCH, top() + 112, stack.getHoverName(),
                    pressed -> selectedSet = id, (graphics, x, y) -> graphics.renderItem(stack, x + 4, y + 4),
                    () -> id.equals(selectedSet));
            button.setTooltip(Tooltip.create(stack.getHoverName()));
            addRenderableWidget(button);
        }
        addRenderableWidget(TexturedButton.wide(left() + 6, top() + 154,
                Component.translatable("screen.cobblemonchess.challenge.time",
                        Component.translatable("preset.cobblemonchess." + ClockPresetIds.ALL.get(presetIndex))),
                button -> {
                    presetIndex = (presetIndex + 1) % ClockPresetIds.ALL.size();
                    rebuildWidgets();
                })).active = challenge.setup();
        addRenderableWidget(TexturedButton.wide(left() + 130, top() + 154,
                Component.translatable("screen.cobblemonchess.challenge.shiny." + (shiny ? "on" : "off")),
                button -> {
                    shiny = !shiny;
                    rebuildWidgets();
                })).active = challenge.setup();
        addRenderableWidget(TexturedButton.wide(left() + 6, top() + 182,
                Component.translatable("screen.cobblemonchess.challenge." + (challenge.setup() ? "send" : "accept")), button -> respond(true)));
        addRenderableWidget(TexturedButton.wide(left() + 130, top() + 182,
                Component.translatable("screen.cobblemonchess.challenge." + (challenge.setup() ? "cancel" : "decline")), button -> respond(false)));
    }

    private void respond(boolean accept) {
        NetworkManager.sendToServer(new ChallengeResponsePayload(accept, challenge.setup(), challenge.opponent(), selectedStyle, selectedSet,
                ClockPresetIds.ALL.get(presetIndex), shiny));
        onClose();
    }

    private static void paintBoard(GuiGraphics graphics, int x, int y, StyleInfo style) {
        int light = 0xFF000000 | style.light();
        int dark = 0xFF000000 | style.dark();
        graphics.fill(x + 4, y + 4, x + 12, y + 12, light);
        graphics.fill(x + 12, y + 4, x + 20, y + 12, dark);
        graphics.fill(x + 4, y + 12, x + 12, y + 20, dark);
        graphics.fill(x + 12, y + 12, x + 20, y + 20, light);
    }

    private static ItemStack stackOf(String id) {
        for (int index = 0; index < ChessSetType.ALL.size(); index++) {
            if (ChessSetType.ALL.get(index).id().equals(id)) {
                return new ItemStack(ModItems.CHESS_SETS.get(index).get());
            }
        }
        return ItemStack.EMPTY;
    }

    private static Component styleName(String id) {
        return Component.translatable("board.cobblemonchess." + id);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(PANEL, left(), top(), 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int center = width / 2;
        graphics.drawCenteredString(font, title, center, top() + 10, 0xFFFFFF);
        graphics.drawString(font, Component.translatable("screen.cobblemonchess.challenge." + (challenge.setup() ? "board" : "board_fixed")),
                left() + 10, top() + 26, 0xE9C98A);
        graphics.drawCenteredString(font, styleName(selectedStyle), center, top() + 92, 0xC8C8C8);
        graphics.drawString(font, Component.translatable("screen.cobblemonchess.challenge.set"),
                left() + 10, top() + 100, 0xE9C98A);
        Component set = selectedSet.isEmpty()
                ? Component.translatable("screen.cobblemonchess.challenge.default_set")
                : stackOf(selectedSet).getHoverName();
        graphics.drawCenteredString(font, set, center, top() + 142, 0xC8C8C8);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
