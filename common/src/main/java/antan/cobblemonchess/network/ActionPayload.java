package antan.cobblemonchess.network;

import antan.cobblemonchess.CobblemonChess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ActionPayload(MatchAction action) implements CustomPacketPayload {
    public static final Type<ActionPayload> TYPE = new Type<>(CobblemonChess.id("action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> CODEC = StreamCodec.of(
            (buffer, value) -> buffer.writeEnum(value.action()),
            buffer -> new ActionPayload(buffer.readEnum(MatchAction.class)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
