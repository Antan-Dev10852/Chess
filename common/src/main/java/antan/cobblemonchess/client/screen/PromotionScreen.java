package antan.cobblemonchess.client.screen;

import antan.cobblemonchess.chess.PieceType;
import antan.cobblemonchess.network.MoveData;
import antan.cobblemonchess.network.MovePayload;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

public final class PromotionScreen extends PanelScreen {
    private final List<MoveData> moves;

    public PromotionScreen(List<MoveData> moves) {
        super(Component.translatable("screen.cobblemonchess.promotion"));
        this.moves = List.copyOf(moves);
    }

    @Override
    protected void init() {
        int x = left() + (PANEL_WIDTH - moves.size() * 36 + 4) / 2;
        for (MoveData move : moves) {
            String piece = PieceType.values()[move.promotion()].name().toLowerCase(Locale.ROOT);
            addRenderableWidget(TexturedButton.piece(x, top() + 60,
                    Component.translatable("screen.cobblemonchess.piece." + piece), piece, button -> {
                        NetworkManager.sendToServer(new MovePayload(move));
                        onClose();
                    }));
            x += 36;
        }
    }
}
