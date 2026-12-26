package antan.cobblemonchess.network;

import antan.cobblemonchess.chess.Move;
import antan.cobblemonchess.chess.PieceType;
import antan.cobblemonchess.chess.Square;
import antan.cobblemonchess.match.ChallengeManager;
import antan.cobblemonchess.match.MatchManager;
import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public final class ChessNetworking {
    private ChessNetworking() {
    }

    public static void register() {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, MovePayload.TYPE, MovePayload.CODEC,
                (payload, context) -> context.queue(() -> {
                    if (context.getPlayer() instanceof ServerPlayer player) {
                        move(player, payload.move());
                    }
                }));
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, ActionPayload.TYPE, ActionPayload.CODEC,
                (payload, context) -> context.queue(() -> {
                    if (context.getPlayer() instanceof ServerPlayer player) {
                        act(player, payload.action());
                    }
                }));
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, ChallengeResponsePayload.TYPE,
                ChallengeResponsePayload.CODEC, (payload, context) -> context.queue(() -> {
                    if (context.getPlayer() instanceof ServerPlayer player) {
                        ChallengeManager.respond(player, payload.accept(), payload.style(), payload.set(),
                                payload.preset(), payload.shiny());
                    }
                }));
        if (Platform.getEnvironment() == Env.SERVER) {
            NetworkManager.registerS2CPayloadType(BoardStatePayload.TYPE, BoardStatePayload.CODEC);
            NetworkManager.registerS2CPayloadType(ChallengePayload.TYPE, ChallengePayload.CODEC);
            NetworkManager.registerS2CPayloadType(CoinFlipPayload.TYPE, CoinFlipPayload.CODEC);
        }
    }

    public static boolean send(ServerPlayer player, CustomPacketPayload payload) {
        if (NetworkManager.canPlayerReceive(player, payload.type())) {
            NetworkManager.sendToPlayer(player, payload);
            return true;
        }
        return false;
    }

    private static void move(ServerPlayer player, MoveData data) {
        PieceType[] types = PieceType.values();
        if (data.from() < 0 || data.from() >= Square.COUNT || data.to() < 0 || data.to() >= Square.COUNT
                || data.promotion() < -1 || data.promotion() >= types.length) {
            return;
        }
        PieceType promotion = data.promotion() < 0 ? null : types[data.promotion()];
        MatchManager.move(player, new Move(Square.of(data.from()), Square.of(data.to()), promotion));
    }

    private static void act(ServerPlayer player, MatchAction action) {
        switch (action) {
            case RESIGN -> MatchManager.resign(player);
            case OFFER_DRAW -> MatchManager.offerDraw(player);
            case REFUSE_DRAW -> MatchManager.declineDraw(player);
            case CLAIM_DRAW -> MatchManager.claimDraw(player);
            case UNDO -> MatchManager.undo(player);
            case LEAVE -> MatchManager.leave(player);
        }
    }
}
