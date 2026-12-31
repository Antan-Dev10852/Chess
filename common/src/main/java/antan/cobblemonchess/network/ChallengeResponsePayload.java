package antan.cobblemonchess.network;

import java.util.UUID;
import antan.cobblemonchess.CobblemonChess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ChallengeResponsePayload(boolean accept, boolean setup, UUID opponent, String style, String set, String preset, boolean shiny) implements CustomPacketPayload {
    private static final int MAX_LENGTH = 64;

    public static final Type<ChallengeResponsePayload> TYPE = new Type<>(CobblemonChess.id("challenge_response"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ChallengeResponsePayload> CODEC = StreamCodec.of(
            (buffer, value) -> {
                buffer.writeBoolean(value.accept());
                buffer.writeBoolean(value.setup());
                buffer.writeUUID(value.opponent());
                buffer.writeUtf(value.style(), MAX_LENGTH);
                buffer.writeUtf(value.set(), MAX_LENGTH);
                buffer.writeUtf(value.preset(), MAX_LENGTH);
                buffer.writeBoolean(value.shiny());
            },
            buffer -> new ChallengeResponsePayload(buffer.readBoolean(), buffer.readBoolean(),
                    buffer.readUUID(), buffer.readUtf(MAX_LENGTH),
                    buffer.readUtf(MAX_LENGTH), buffer.readUtf(MAX_LENGTH), buffer.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
