package antan.cobblemonchess.network;

import net.minecraft.network.RegistryFriendlyByteBuf;

public record MoveData(int from, int to, int promotion) {
    void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(from);
        buffer.writeVarInt(to);
        buffer.writeVarInt(promotion + 1);
    }

    static MoveData read(RegistryFriendlyByteBuf buffer) {
        return new MoveData(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt() - 1);
    }
}
