package antan.cobblemonchess.match;

import antan.cobblemonchess.config.BoardStyle;
import antan.cobblemonchess.config.ConfigManager;
import antan.cobblemonchess.config.DefaultBoardStyles;
import antan.cobblemonchess.config.ServerConfig;
import antan.cobblemonchess.item.ChessSetItem;
import antan.cobblemonchess.item.ChessSetType;
import antan.cobblemonchess.network.BoardStatePayload;
import antan.cobblemonchess.network.ChallengePayload;
import antan.cobblemonchess.network.ClockPresetIds;
import antan.cobblemonchess.network.ChessNetworking;
import antan.cobblemonchess.network.CoinFlipPayload;
import antan.cobblemonchess.network.StyleInfo;
import com.cobblemon.mod.common.battles.BattleRegistry;
import dev.architectury.networking.NetworkManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ChallengeManager {
    private static final Map<UUID, Challenge> OUTGOING = new HashMap<>();
    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private ChallengeManager() {
    }

    public static void interact(ServerPlayer player, ServerPlayer target) {
        Challenge incoming = OUTGOING.get(target.getUUID());
        if (incoming != null && incoming.target().equals(player.getUUID())) {
            accept(player, target, DefaultBoardStyles.DEFAULT, "");
        } else {
            challenge(player, target);
        }
    }

    public static void challenge(ServerPlayer challenger, ServerPlayer target) {
        if (!validate(challenger, target)) {
            return;
        }
        Challenge existing = OUTGOING.get(challenger.getUUID());
        if (existing != null && existing.target().equals(target.getUUID())) {
            challenger.sendSystemMessage(Component.translatable("challenge.cobblemonchess.pending", target.getDisplayName()));
            return;
        }
        long expiry = challenger.server.getTickCount() + ConfigManager.server().challenge.timeoutSeconds * 20L;
        OUTGOING.put(challenger.getUUID(), new Challenge(target.getUUID(), expiry, resolveSet(challenger, "")));
        String name = challenger.getGameProfile().getName();
        challenger.sendSystemMessage(Component.translatable("challenge.cobblemonchess.sent", target.getDisplayName()));
        target.sendSystemMessage(Component.translatable("challenge.cobblemonchess.received", challenger.getDisplayName())
                .append(" ")
                .append(button("challenge.cobblemonchess.accept", "accept " + name, ChatFormatting.GREEN))
                .append(" ")
                .append(button("challenge.cobblemonchess.decline", "decline " + name, ChatFormatting.RED)));
        ChessNetworking.send(target, new ChallengePayload(true, name, styles(), ownedIds(target)));
    }

    public static void respond(ServerPlayer player, boolean accept, String style, String set, String preset,
                               boolean shiny) {
        ServerPlayer challenger = challengerOf(player);
        if (challenger == null) {
            player.sendSystemMessage(Component.translatable("challenge.cobblemonchess.none"));
            return;
        }
        if (accept) {
            accept(player, challenger, style, set, preset, shiny);
        } else {
            decline(player, challenger);
        }
    }

    public static void accept(ServerPlayer player, ServerPlayer challenger) {
        accept(player, challenger, DefaultBoardStyles.DEFAULT, "");
    }

    public static void accept(ServerPlayer player, ServerPlayer challenger, String style, String set) {
        accept(player, challenger, style, set, ClockPresetIds.STANDARD, false);
    }

    public static void accept(ServerPlayer player, ServerPlayer challenger, String style, String set, String preset,
                              boolean shiny) {
        if (!isChallenging(challenger, player)) {
            player.sendSystemMessage(Component.translatable("challenge.cobblemonchess.none"));
            return;
        }
        if (!validate(player, challenger)) {
            return;
        }
        Challenge challenge = OUTGOING.remove(challenger.getUUID());
        String styleId = ConfigManager.boardStyles().styles.containsKey(style) ? style : DefaultBoardStyles.DEFAULT;
        boolean challengerWhite = challenger.getRandom().nextBoolean();
        long start = player.server.getTickCount() + ConfigManager.server().challenge.coinFlipSeconds * 20L;
        PENDING.put(challenger.getUUID(), new Pending(challenger.getUUID(), player.getUUID(), styleId,
                challenge.challengerSet(), resolveSet(player, set), challengerWhite, start,
                ClockPresetIds.sanitize(preset), shiny));
        ServerPlayer white = challengerWhite ? challenger : player;
        ServerPlayer black = challengerWhite ? player : challenger;
        CoinFlipPayload flip = new CoinFlipPayload(white.getGameProfile().getName(),
                black.getGameProfile().getName(), challengerWhite);
        ChessNetworking.send(challenger, flip);
        ChessNetworking.send(player, flip);
    }

    public static void decline(ServerPlayer player, ServerPlayer challenger) {
        if (!isChallenging(challenger, player)) {
            player.sendSystemMessage(Component.translatable("challenge.cobblemonchess.none"));
            return;
        }
        OUTGOING.remove(challenger.getUUID());
        ChessNetworking.send(player, ChallengePayload.closed());
        challenger.sendSystemMessage(Component.translatable("challenge.cobblemonchess.declined", player.getDisplayName()));
    }

    public static void tick(MinecraftServer server) {
        OUTGOING.entrySet().removeIf(entry -> {
            if (server.getTickCount() < entry.getValue().expiryTick()) {
                return false;
            }
            ServerPlayer challenger = server.getPlayerList().getPlayer(entry.getKey());
            if (challenger != null) {
                challenger.sendSystemMessage(Component.translatable("challenge.cobblemonchess.expired"));
            }
            ServerPlayer target = server.getPlayerList().getPlayer(entry.getValue().target());
            if (target != null) {
                ChessNetworking.send(target, ChallengePayload.closed());
            }
            return true;
        });
        PENDING.values().removeIf(pending -> {
            if (server.getTickCount() < pending.startTick()) {
                return false;
            }
            begin(server, pending);
            return true;
        });
    }

    public static void forget(UUID playerId) {
        OUTGOING.remove(playerId);
        OUTGOING.values().removeIf(challenge -> challenge.target().equals(playerId));
        PENDING.values().removeIf(pending -> pending.challenger().equals(playerId) || pending.target().equals(playerId));
    }

    public static void clear() {
        OUTGOING.clear();
        PENDING.clear();
    }

    private static void begin(MinecraftServer server, Pending pending) {
        ServerPlayer challenger = server.getPlayerList().getPlayer(pending.challenger());
        ServerPlayer target = server.getPlayerList().getPlayer(pending.target());
        if (challenger == null || target == null) {
            return;
        }
        ServerPlayer white = pending.challengerWhite() ? challenger : target;
        ServerPlayer black = pending.challengerWhite() ? target : challenger;
        String whiteSet = pending.challengerWhite() ? pending.challengerSet() : pending.targetSet();
        String blackSet = pending.challengerWhite() ? pending.targetSet() : pending.challengerSet();
        if (!MatchManager.start(white, black, pending.style(), whiteSet, blackSet, pending.preset(), pending.shiny())) {
            challenger.sendSystemMessage(Component.translatable("challenge.cobblemonchess.failed"));
            target.sendSystemMessage(Component.translatable("challenge.cobblemonchess.failed"));
        }
    }

    private static ServerPlayer challengerOf(ServerPlayer target) {
        for (Map.Entry<UUID, Challenge> entry : OUTGOING.entrySet()) {
            if (entry.getValue().target().equals(target.getUUID())) {
                return target.server.getPlayerList().getPlayer(entry.getKey());
            }
        }
        return null;
    }

    private static boolean isChallenging(ServerPlayer challenger, ServerPlayer target) {
        Challenge challenge = OUTGOING.get(challenger.getUUID());
        return challenge != null && challenge.target().equals(target.getUUID());
    }

    private static boolean isPending(UUID playerId) {
        return PENDING.values().stream()
                .anyMatch(pending -> pending.challenger().equals(playerId) || pending.target().equals(playerId));
    }

    private static List<ChessSetType> owned(ServerPlayer player) {
        Set<ChessSetType> found = new LinkedHashSet<>();
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.getItem() instanceof ChessSetItem item) {
                found.add(item.type());
            }
        }
        return ChessSetType.ALL.stream().filter(found::contains).toList();
    }

    private static List<String> ownedIds(ServerPlayer player) {
        return owned(player).stream().map(ChessSetType::id).toList();
    }

    private static String resolveSet(ServerPlayer player, String requested) {
        List<ChessSetType> owned = owned(player);
        for (ChessSetType type : owned) {
            if (type.id().equals(requested)) {
                return type.pieceSet();
            }
        }
        return ChessSetItem.held(player).map(item -> item.type().pieceSet())
                .orElseGet(() -> owned.isEmpty() ? ConfigManager.server().pieces.activeSet : owned.getFirst().pieceSet());
    }

    private static List<StyleInfo> styles() {
        List<StyleInfo> styles = new ArrayList<>();
        ConfigManager.boardStyles().styles.forEach((id, style) ->
                styles.add(new StyleInfo(id, color(style.light), color(style.dark))));
        return styles;
    }

    private static int color(String blockId) {
        ResourceLocation id = ResourceLocation.tryParse(blockId);
        return id == null ? 0xCCCCCC : BuiltInRegistries.BLOCK.getOptional(id)
                .map(block -> block.defaultMapColor().col).orElse(0xCCCCCC);
    }

    private static boolean validate(ServerPlayer player, ServerPlayer other) {
        ServerConfig.Challenge config = ConfigManager.server().challenge;
        String problem = null;
        if (player == other) {
            problem = "self";
        } else if (!player.hasPermissions(ConfigManager.server().permissions.challengeLevel)
                || !other.hasPermissions(ConfigManager.server().permissions.challengeLevel)) {
            problem = "permission";
        } else if (config.requireClientMod && !(NetworkManager.canPlayerReceive(player, BoardStatePayload.TYPE)
                && NetworkManager.canPlayerReceive(other, BoardStatePayload.TYPE))) {
            problem = "nomod";
        } else if (MatchManager.activeMatches().size() >= ConfigManager.server().arena.maxMatches) {
            problem = "full";
        } else if (player.isSpectator() || other.isSpectator() || !player.isAlive() || !other.isAlive()) {
            problem = "unavailable";
        } else if (MatchManager.matchOf(player.getUUID()).isPresent()
                || MatchManager.matchOf(other.getUUID()).isPresent()
                || isPending(player.getUUID()) || isPending(other.getUUID())) {
            problem = "busy";
        } else if (BattleRegistry.getBattleByParticipatingPlayer(player) != null
                || BattleRegistry.getBattleByParticipatingPlayer(other) != null) {
            problem = "battle";
        } else if (player.level() != other.level()
                || player.distanceToSqr(other) > (double) config.maxDistance * config.maxDistance) {
            problem = "distance";
        } else if (config.requireBothHoldingSet
                && !(ChessSetItem.held(player).isPresent() && ChessSetItem.held(other).isPresent())) {
            problem = "holding";
        }
        if (problem == null) {
            return true;
        }
        player.sendSystemMessage(Component.translatable("challenge.cobblemonchess.error." + problem));
        return false;
    }

    private static Component button(String key, String command, ChatFormatting color) {
        return Component.translatable(key).withStyle(style -> style.withColor(color)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/cobblemonchess " + command)));
    }

    private record Challenge(UUID target, long expiryTick, String challengerSet) {
    }

    private record Pending(UUID challenger, UUID target, String style, String challengerSet, String targetSet,
                           boolean challengerWhite, long startTick, String preset, boolean shiny) {
    }
}
