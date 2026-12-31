package antan.cobblemonchess.client.screen;

import antan.cobblemonchess.client.ClientMatch;
import antan.cobblemonchess.network.ActionPayload;
import antan.cobblemonchess.network.MatchAction;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.chat.Component;

public final class MatchScreen extends PanelScreen {
    private boolean confirmingResign;

    public MatchScreen() {
        super(Component.translatable("screen.cobblemonchess.match"));
    }

    @Override
    protected void init() {
        int x = left() + (PANEL_WIDTH - 120) / 2;
        int y = top() + 26;
        if (!ClientMatch.isPlaying()) {
            addRenderableWidget(TexturedButton.wide(x, y, label("leave"), button -> send(MatchAction.LEAVE)));
            return;
        }
        boolean offered = ClientMatch.state().drawOffered();
        addRenderableWidget(TexturedButton.wide(x, y, label(offered ? "accept_draw" : "offer_draw"),
                button -> send(MatchAction.OFFER_DRAW)));
        addRenderableWidget(TexturedButton.wide(x, y + 24, label("refuse_offer"),
                button -> send(MatchAction.REFUSE))).active = offered || ClientMatch.state().undoOffered();
        addRenderableWidget(TexturedButton.wide(x, y + 48, label("claim_draw"),
                button -> send(MatchAction.CLAIM_DRAW)));
        addRenderableWidget(TexturedButton.wide(x, y + 96, label(ClientMatch.state().undoOffered() ? "accept_undo" : "undo"),
                button -> send(MatchAction.UNDO)));
        addRenderableWidget(TexturedButton.wide(x, y + 72, label(confirmingResign ? "confirm_resign" : "resign"),
                button -> {
                    if (confirmingResign) {
                        send(MatchAction.RESIGN);
                    } else {
                        confirmingResign = true;
                        rebuildWidgets();
                    }
                }));
    }

    private void send(MatchAction action) {
        NetworkManager.sendToServer(new ActionPayload(action));
        onClose();
    }

    private static Component label(String key) {
        return Component.translatable("screen.cobblemonchess." + key);
    }
}
