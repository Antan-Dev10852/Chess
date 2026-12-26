package antan.cobblemonchess.network;

import antan.cobblemonchess.CobblemonChess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ChallengeResponsePayload(boolean accept, String style, String set, String preset, boolean shiny) implements CustomPacketPayload {
    private static final int MAX_LENGTH = 64;

    public static final Type<ChallengeResponsePayload> TYPE = new Type<>(CobblemonChess.id("challenge_response"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ChallengeResponsePayload> CODEC = StreamCodec.of(
            (buffer, value) -> {
                buffer.writeBoolean(value.accept());
                buffer.writeUtf(value.style(), MAX_LENGTH);
                buffer.writeUtf(value.set(), MAX_LENGTH);
                buffer.writeUtf(value.preset(), MAX_LENGTH);
                buffer.writeBoolean(value.shiny());
            },
            buffer -> new ChallengeResponsePayload(buffer.readBoolean(), buffer.readUtf(MAX_LENGTH),
                    buffer.readUtf(MAX_LENGTH), buffer.readUtf(MAX_LENGTH), buffer.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
