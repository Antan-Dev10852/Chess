package antan.cobblemonchess.network;

import antan.cobblemonchess.CobblemonChess;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

public record BoardStatePayload(
        boolean active,
        int role,
        BlockPos origin,
        int squareSize,
        byte[] pieces,
        int sideToMove,
        boolean clock,
        long whiteMillis,
        long blackMillis,
        String whiteName,
        String blackName,
        List<MoveData> legalMoves,
        int lastFrom,
        int lastTo,
        boolean drawOffered,
        boolean over,
        List<String> history,
        boolean undoOffered
) implements CustomPacketPayload {
    public static final int ROLE_WHITE = 0;
    public static final int ROLE_BLACK = 1;
    public static final int ROLE_SPECTATOR = 2;
    private static final int MAX_MOVES = 512;
    private static final int MAX_HISTORY = 16;

    public static final Type<BoardStatePayload> TYPE = new Type<>(CobblemonChess.id("board_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BoardStatePayload> CODEC =
            StreamCodec.of((buffer, value) -> value.write(buffer), BoardStatePayload::read);

    public static BoardStatePayload inactive() {
        return new BoardStatePayload(false, ROLE_SPECTATOR, BlockPos.ZERO, 1, new byte[64], 0, false, 0L, 0L,
                "", "", List.of(), -1, -1, false, true, List.of(), false);
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeBoolean(active);
        buffer.writeVarInt(role);
        buffer.writeBlockPos(origin);
        buffer.writeVarInt(squareSize);
        buffer.writeByteArray(pieces);
        buffer.writeVarInt(sideToMove);
        buffer.writeBoolean(clock);
        buffer.writeLong(whiteMillis);
        buffer.writeLong(blackMillis);
        buffer.writeUtf(whiteName);
        buffer.writeUtf(blackName);
        buffer.writeVarInt(legalMoves.size());
        legalMoves.forEach(move -> move.write(buffer));
        buffer.writeVarInt(lastFrom);
        buffer.writeVarInt(lastTo);
        buffer.writeBoolean(drawOffered);
        buffer.writeBoolean(over);
        buffer.writeVarInt(history.size());
        history.forEach(buffer::writeUtf);
        buffer.writeBoolean(undoOffered);
    }

    private static BoardStatePayload read(RegistryFriendlyByteBuf buffer) {
        boolean active = buffer.readBoolean();
        int role = buffer.readVarInt();
        BlockPos origin = buffer.readBlockPos();
        int squareSize = buffer.readVarInt();
        byte[] pieces = buffer.readByteArray(64);
        int sideToMove = buffer.readVarInt();
        boolean clock = buffer.readBoolean();
        long whiteMillis = buffer.readLong();
        long blackMillis = buffer.readLong();
        String whiteName = buffer.readUtf();
        String blackName = buffer.readUtf();
        int count = Math.min(buffer.readVarInt(), MAX_MOVES);
        List<MoveData> moves = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            moves.add(MoveData.read(buffer));
        }
        int lastFrom = buffer.readVarInt();
        int lastTo = buffer.readVarInt();
        boolean drawOffered = buffer.readBoolean();
        boolean over = buffer.readBoolean();
        int entries = Math.min(buffer.readVarInt(), MAX_HISTORY);
        List<String> history = new ArrayList<>(entries);
        for (int index = 0; index < entries; index++) {
            history.add(buffer.readUtf(32));
        }
        return new BoardStatePayload(active, role, origin, squareSize, pieces, sideToMove, clock, whiteMillis,
                blackMillis, whiteName, blackName, moves, lastFrom, lastTo, drawOffered, over, history,
                buffer.readBoolean());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
