package antan.cobblemonchess;

import antan.cobblemonchess.arena.ChessPiece;
import antan.cobblemonchess.command.ChessCommands;
import antan.cobblemonchess.config.ConfigManager;
import antan.cobblemonchess.match.ChallengeManager;
import antan.cobblemonchess.match.MatchManager;
import antan.cobblemonchess.network.ChessNetworking;
import antan.cobblemonchess.piece.PieceSpeciesResolver;
import antan.cobblemonchess.registry.ModCreativeTabs;
import antan.cobblemonchess.registry.ModItems;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CobblemonChess {
    public static final String MOD_ID = "cobblemonchess";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private CobblemonChess() {
    }

    public static void init() {
        LOGGER.info("Initializing Cobblemon Chess");
        ModItems.register();
        ModCreativeTabs.register();
        ChessNetworking.register();
        LifecycleEvent.SERVER_BEFORE_START.register(ConfigManager::loadServer);
        LifecycleEvent.SERVER_STARTED.register(server -> {
            PieceSpeciesResolver.repairAll();
            MatchManager.recover(server);
        });
        LifecycleEvent.SERVER_STOPPING.register(server -> {
            MatchManager.shutdown(server);
            ChallengeManager.clear();
        });
        TickEvent.SERVER_POST.register(server -> {
            ChallengeManager.tick(server);
            MatchManager.tick(server);
        });
        PlayerEvent.PLAYER_JOIN.register(MatchManager::playerJoined);
        PlayerEvent.PLAYER_QUIT.register(player -> {
            ChallengeManager.forget(player.getUUID());
            MatchManager.playerQuit(player);
        });
        EntityEvent.LIVING_HURT.register((entity, source, amount) ->
                entity instanceof Player player && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                        && MatchManager.isProtected(player.getUUID())
                        ? EventResult.interruptFalse()
                        : EventResult.pass());
        EntityEvent.ADD.register((entity, level) ->
                !level.isClientSide() && ChessPiece.isOrphan(entity) ? EventResult.interruptFalse() : EventResult.pass());
        CommandRegistrationEvent.EVENT.register((dispatcher, registryAccess, selection) -> ChessCommands.register(dispatcher));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
