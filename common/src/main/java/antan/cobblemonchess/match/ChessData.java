package antan.cobblemonchess.match;

import antan.cobblemonchess.CobblemonChess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;

public final class ChessData extends SavedData {
    private static final SavedData.Factory<ChessData> FACTORY = new SavedData.Factory<>(ChessData::new, ChessData::load, null);

    private final Map<UUID, ReturnPoint> returnPoints = new HashMap<>();
    private final Map<UUID, PlayerRecord> records = new HashMap<>();

    private final Map<BlockPos, Integer> builtBoards = new HashMap<>();

    public static ChessData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, CobblemonChess.MOD_ID);
    }

    public Optional<ReturnPoint> returnPoint(UUID playerId) {
        return Optional.ofNullable(returnPoints.get(playerId));
    }

    void putReturnPoint(UUID playerId, ReturnPoint point) {
        returnPoints.putIfAbsent(playerId, point);
        setDirty();
    }

    void removeReturnPoint(UUID playerId) {
        if (returnPoints.remove(playerId) != null) {
            setDirty();
        }
    }

    public void addBoard(BlockPos origin, int squareSize) {
        builtBoards.put(origin.immutable(), squareSize);
        setDirty();
    }

    public void removeBoard(BlockPos origin) {
        if (builtBoards.remove(origin) != null) {
            setDirty();
        }
    }

    public List<Map.Entry<BlockPos, Integer>> builtBoards() {
        return new ArrayList<>(builtBoards.entrySet());
    }

    public PlayerRecord record(UUID playerId) {
        return records.getOrDefault(playerId, PlayerRecord.EMPTY);
    }

    public Map<UUID, PlayerRecord> allRecords() {
        return Map.copyOf(records);
    }

    void updateRecord(UUID playerId, UnaryOperator<PlayerRecord> update) {
        records.put(playerId, update.apply(record(playerId)));
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag points = new ListTag();
        returnPoints.forEach((playerId, point) -> {
            CompoundTag entry = point.save();
            entry.putUUID("player", playerId);
            points.add(entry);
        });
        ListTag recordList = new ListTag();
        records.forEach((playerId, record) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("player", playerId);
            entry.putInt("wins", record.wins());
            entry.putInt("losses", record.losses());
            entry.putInt("draws", record.draws());
            entry.putInt("rating", record.rating());
            recordList.add(entry);
        });
        ListTag boards = new ListTag();
        builtBoards.forEach((origin, squareSize) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("origin", origin.asLong());
            entry.putInt("squareSize", squareSize);
            boards.add(entry);
        });
        tag.put("boards", boards);
        tag.put("returnPoints", points);
        tag.put("records", recordList);
        return tag;
    }

    private static ChessData load(CompoundTag tag, HolderLookup.Provider registries) {
        ChessData data = new ChessData();
        ListTag boards = tag.getList("boards", Tag.TAG_COMPOUND);
        for (int index = 0; index < boards.size(); index++) {
            CompoundTag entry = boards.getCompound(index);
            data.builtBoards.put(BlockPos.of(entry.getLong("origin")), entry.getInt("squareSize"));
        }
        ListTag points = tag.getList("returnPoints", Tag.TAG_COMPOUND);
        for (int index = 0; index < points.size(); index++) {
            CompoundTag entry = points.getCompound(index);
            data.returnPoints.put(entry.getUUID("player"), ReturnPoint.load(entry));
        }
        ListTag recordList = tag.getList("records", Tag.TAG_COMPOUND);
        for (int index = 0; index < recordList.size(); index++) {
            CompoundTag entry = recordList.getCompound(index);
            data.records.put(entry.getUUID("player"),
                    new PlayerRecord(entry.getInt("wins"), entry.getInt("losses"), entry.getInt("draws"),
                            entry.contains("rating") ? entry.getInt("rating") : PlayerRecord.START_RATING));
        }
        return data;
    }
}
