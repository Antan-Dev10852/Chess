package antan.cobblemonchess.client;

import antan.cobblemonchess.client.screen.ConfigScreen;
import antan.cobblemonchess.client.screen.ChallengeScreen;
import antan.cobblemonchess.client.screen.CoinFlipScreen;
import antan.cobblemonchess.client.screen.MatchScreen;
import antan.cobblemonchess.config.ConfigManager;
import antan.cobblemonchess.network.BoardStatePayload;
import antan.cobblemonchess.network.ChallengePayload;
import antan.cobblemonchess.network.CoinFlipPayload;
import com.mojang.blaze3d.platform.InputConstants;
import dev.architectury.event.events.client.ClientGuiEvent;
import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.event.events.client.ClientRawInputEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.networking.NetworkManager;
import dev.architectury.registry.client.keymappings.KeyMappingRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class CobblemonChessClient {
    private static final KeyMapping MENU_KEY = new KeyMapping("key.cobblemonchess.menu",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.cobblemonchess");

    private CobblemonChessClient() {
    }

    private static void showChallenge(ChallengePayload payload) {
        Minecraft client = Minecraft.getInstance();
        if (payload.open()) {
            client.setScreen(new ChallengeScreen(payload));
        } else if (client.screen instanceof ChallengeScreen screen && screen.opponent().equals(payload.opponent())) {
            client.setScreen(null);
        }
    }

    public static void init() {
        ConfigManager.loadClient();
        KeyMappingRegistry.register(MENU_KEY);
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, BoardStatePayload.TYPE, BoardStatePayload.CODEC,
                (payload, context) -> context.queue(() -> ClientMatch.update(payload)));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, ChallengePayload.TYPE, ChallengePayload.CODEC,
                (payload, context) -> context.queue(() -> showChallenge(payload)));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, CoinFlipPayload.TYPE, CoinFlipPayload.CODEC,
                (payload, context) -> context.queue(() ->
                        Minecraft.getInstance().setScreen(new CoinFlipScreen(payload))));
        ClientRawInputEvent.MOUSE_CLICKED_PRE.register((client, button, action, mods) ->
                BoardInput.click(client, button, action));
        ClientGuiEvent.RENDER_HUD.register((graphics, delta) -> ChessHud.render(graphics));
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(player -> ClientMatch.reset());
        ClientTickEvent.CLIENT_POST.register(client -> {
            while (MENU_KEY.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(ClientMatch.state().active() ? new MatchScreen() : new ConfigScreen());
                }
            }
        });
    }
}
