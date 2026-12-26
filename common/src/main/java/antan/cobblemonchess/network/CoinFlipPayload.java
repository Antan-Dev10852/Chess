package antan.cobblemonchess.network;

import antan.cobblemonchess.CobblemonChess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record CoinFlipPayload(String whiteName, String blackName, boolean challengerWhite)
        implements CustomPacketPayload {
    public static final Type<CoinFlipPayload> TYPE = new Type<>(CobblemonChess.id("coin_flip"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CoinFlipPayload> CODEC = StreamCodec.of(
            (buffer, value) -> {
                buffer.writeUtf(value.whiteName());
                buffer.writeUtf(value.blackName());
                buffer.writeBoolean(value.challengerWhite());
            },
            buffer -> new CoinFlipPayload(buffer.readUtf(), buffer.readUtf(), buffer.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
