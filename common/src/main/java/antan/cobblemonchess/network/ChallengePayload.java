package antan.cobblemonchess.network;

import antan.cobblemonchess.CobblemonChess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

public record ChallengePayload(boolean open, String challenger, List<StyleInfo> styles, List<String> ownedSets)
        implements CustomPacketPayload {
    private static final int MAX_STYLES = 64;
    private static final int MAX_SETS = 32;

    public static final Type<ChallengePayload> TYPE = new Type<>(CobblemonChess.id("challenge"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ChallengePayload> CODEC =
            StreamCodec.of((buffer, value) -> value.write(buffer), ChallengePayload::read);

    public static ChallengePayload closed() {
        return new ChallengePayload(false, "", List.of(), List.of());
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeBoolean(open);
        buffer.writeUtf(challenger);
        buffer.writeVarInt(styles.size());
        for (StyleInfo style : styles) {
            buffer.writeUtf(style.id());
            buffer.writeInt(style.light());
            buffer.writeInt(style.dark());
        }
        buffer.writeVarInt(ownedSets.size());
        ownedSets.forEach(buffer::writeUtf);
    }

    private static ChallengePayload read(RegistryFriendlyByteBuf buffer) {
        boolean open = buffer.readBoolean();
        String challenger = buffer.readUtf();
        int styleCount = Math.min(buffer.readVarInt(), MAX_STYLES);
        List<StyleInfo> styles = new ArrayList<>(styleCount);
        for (int index = 0; index < styleCount; index++) {
            styles.add(new StyleInfo(buffer.readUtf(), buffer.readInt(), buffer.readInt()));
        }
        int setCount = Math.min(buffer.readVarInt(), MAX_SETS);
        List<String> sets = new ArrayList<>(setCount);
        for (int index = 0; index < setCount; index++) {
            sets.add(buffer.readUtf());
        }
        return new ChallengePayload(open, challenger, styles, sets);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
