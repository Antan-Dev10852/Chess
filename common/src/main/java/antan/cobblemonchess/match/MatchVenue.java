package antan.cobblemonchess.match;

import antan.cobblemonchess.arena.ArenaBoard;
import antan.cobblemonchess.chess.MoveResult;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

public interface MatchVenue {
    boolean open(Match match, ServerPlayer white, ServerPlayer black);

    boolean spectate(Match match, ServerPlayer spectator);

    void contain(MinecraftServer server, Match match);

    void close(MinecraftServer server, Match match);

    void move(MinecraftServer server, Match match, MoveResult result);

    void tick(MinecraftServer server);

    void recover(MinecraftServer server);

    void refresh(Match match);

    void reset(Match match);

    boolean view(Match match, ServerPlayer spectator, String mode);

    Optional<ArenaBoard> board(Match match);
}
