package antan.cobblemonchess.match;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

public record ReturnPoint(ResourceLocation dimension, double x, double y, double z,
                          float yaw, float pitch, GameType gameType) {
    public static ReturnPoint of(ServerPlayer player) {
        return new ReturnPoint(player.serverLevel().dimension().location(), player.getX(), player.getY(), player.getZ(),
                player.getYRot(), player.getXRot(), player.gameMode.getGameModeForPlayer());
    }

    public void restore(ServerPlayer player) {
        MinecraftServer server = player.server;
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
        player.stopRiding();
        if (level == null) {
            ServerLevel overworld = server.overworld();
            BlockPos spawn = overworld.getSharedSpawnPos();
            player.teleportTo(overworld, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, yaw, pitch);
        } else {
            player.teleportTo(level, x, y, z, yaw, pitch);
        }
        player.setGameMode(gameType);
        player.resetFallDistance();
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("dimension", dimension.toString());
        tag.putDouble("x", x);
        tag.putDouble("y", y);
        tag.putDouble("z", z);
        tag.putFloat("yaw", yaw);
        tag.putFloat("pitch", pitch);
        tag.putString("gameType", gameType.getName());
        return tag;
    }

    static ReturnPoint load(CompoundTag tag) {
        return new ReturnPoint(ResourceLocation.parse(tag.getString("dimension")),
                tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"),
                tag.getFloat("yaw"), tag.getFloat("pitch"),
                GameType.byName(tag.getString("gameType"), GameType.SURVIVAL));
    }
}
