package antan.cobblemonchess.network;

import antan.cobblemonchess.CobblemonChess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record MovePayload(MoveData move) implements CustomPacketPayload {
    public static final Type<MovePayload> TYPE = new Type<>(CobblemonChess.id("move"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MovePayload> CODEC = StreamCodec.of(
            (buffer, value) -> value.move().write(buffer), buffer -> new MovePayload(MoveData.read(buffer)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
