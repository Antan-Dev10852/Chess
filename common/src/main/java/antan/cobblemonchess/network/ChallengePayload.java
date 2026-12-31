package antan.cobblemonchess.network;

import antan.cobblemonchess.CobblemonChess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record ChallengePayload(boolean open, boolean setup, UUID opponent, String opponentName, List<StyleInfo> styles,
                               List<String> ownedSets, String heldSet, String style, String preset, boolean shiny)
        implements CustomPacketPayload {
    private static final int MAX_STYLES = 64;
    private static final int MAX_SETS = 32;
    public static final Type<ChallengePayload> TYPE = new Type<>(CobblemonChess.id("challenge"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ChallengePayload> CODEC =
            StreamCodec.of((buffer, value) -> value.write(buffer), ChallengePayload::read);

    public static ChallengePayload closed(UUID opponent) {
        return new ChallengePayload(false, false, opponent, "", List.of(), List.of(), "", "", "", false);
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeBoolean(open);
        buffer.writeBoolean(setup);
        buffer.writeUUID(opponent);
        buffer.writeUtf(opponentName);
        buffer.writeVarInt(styles.size());
        for (StyleInfo style : styles) {
            buffer.writeUtf(style.id());
            buffer.writeInt(style.light());
            buffer.writeInt(style.dark());
        }
        buffer.writeVarInt(ownedSets.size());
        ownedSets.forEach(buffer::writeUtf);
        buffer.writeUtf(heldSet);
        buffer.writeUtf(style);
        buffer.writeUtf(preset);
        buffer.writeBoolean(shiny);
    }

    private static ChallengePayload read(RegistryFriendlyByteBuf buffer) {
        boolean open = buffer.readBoolean();
        boolean setup = buffer.readBoolean();
        UUID opponent = buffer.readUUID();
        String opponentName = buffer.readUtf();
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
        return new ChallengePayload(open, setup, opponent, opponentName, styles, sets, buffer.readUtf(),
                buffer.readUtf(), buffer.readUtf(), buffer.readBoolean());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
