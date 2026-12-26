package antan.cobblemonchess.command;

import antan.cobblemonchess.chess.Move;
import antan.cobblemonchess.chess.PieceColor;
import antan.cobblemonchess.chess.PieceType;
import antan.cobblemonchess.chess.Square;
import antan.cobblemonchess.config.ConfigManager;
import antan.cobblemonchess.match.ChallengeManager;
import antan.cobblemonchess.match.ChessData;
import antan.cobblemonchess.match.MatchManager;
import antan.cobblemonchess.match.PlayerRecord;
import antan.cobblemonchess.match.RematchManager;
import antan.cobblemonchess.piece.PieceSpeciesResolver;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

public final class ChessCommands {
    private ChessCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("cobblemonchess")
                .then(Commands.literal("admin")
                        .requires(source -> source.hasPermission(ConfigManager.server().permissions.adminLevel))
                        .then(Commands.literal("list").executes(context -> games(context.getSource())))
                        .then(Commands.literal("end")
                                .then(Commands.argument("player", EntityArgument.player()).executes(context -> {
                                    var target = EntityArgument.getPlayer(context, "player");
                                    var match = MatchManager.matchOf(target.getUUID());
                                    if (match.isEmpty()) {
                                        context.getSource().sendFailure(
                                                Component.translatable("commands.cobblemonchess.rejected"));
                                        return 0;
                                    }
                                    MatchManager.cancel(context.getSource().getServer(), match.get());
                                    return 1;
                                })))
                        .then(Commands.literal("clean").executes(context -> clean(context.getSource())))
                        .then(Commands.literal("species").executes(context -> species(context.getSource()))))
                .then(Commands.literal("reload")
                        .requires(source -> source.hasPermission(ConfigManager.server().permissions.adminLevel))
                        .executes(context -> reload(context.getSource())))
                .then(targeted("accept", ChallengeManager::accept))
                .then(targeted("decline", ChallengeManager::decline))
                .then(Commands.literal("spectate")
                        .requires(source -> source.hasPermission(ConfigManager.server().permissions.spectateLevel))
                        .then(Commands.argument("player", EntityArgument.player()).executes(context -> {
                            if (MatchManager.spectate(context.getSource().getPlayerOrException(),
                                    EntityArgument.getPlayer(context, "player"))) {
                                return 1;
                            }
                            context.getSource().sendFailure(Component.translatable("commands.cobblemonchess.rejected"));
                            return 0;
                        })))
                .then(action("leave", MatchManager::leave))
                .then(action("resign", MatchManager::resign))
                .then(action("draw", MatchManager::offerDraw))
                .then(action("refuse", MatchManager::declineDraw))
                .then(action("claim", MatchManager::claimDraw))
                .then(action("undo", MatchManager::undo))
                .then(Commands.literal("games").executes(context -> games(context.getSource())))
                .then(Commands.literal("view")
                        .then(view("white"))
                        .then(view("black"))
                        .then(view("top"))
                        .then(view("side")))
                .then(action("rematch", RematchManager::request))
                .then(Commands.literal("stats")
                        .executes(context -> stats(context.getSource(), context.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(context -> stats(context.getSource(),
                                        EntityArgument.getPlayer(context, "player")))))
                .then(Commands.literal("top").executes(context -> top(context.getSource())))
                .then(Commands.literal("move")
                        .then(Commands.argument("from", StringArgumentType.word())
                                .then(Commands.argument("to", StringArgumentType.word())
                                        .executes(context -> move(context, PieceType.QUEEN))
                                        .then(promotion(PieceType.QUEEN))
                                        .then(promotion(PieceType.ROOK))
                                        .then(promotion(PieceType.BISHOP))
                                        .then(promotion(PieceType.KNIGHT)))))) ;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> targeted(
            String name, BiConsumer<ServerPlayer, ServerPlayer> handler) {
        return Commands.literal(name)
                .then(Commands.argument("player", EntityArgument.player()).executes(context -> {
                    handler.accept(context.getSource().getPlayerOrException(), EntityArgument.getPlayer(context, "player"));
                    return 1;
                }));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> action(String name, Predicate<ServerPlayer> handler) {
        return Commands.literal(name).executes(context -> {
            if (handler.test(context.getSource().getPlayerOrException())) {
                return 1;
            }
            context.getSource().sendFailure(Component.translatable("commands.cobblemonchess.rejected"));
            return 0;
        });
    }

    private static LiteralArgumentBuilder<CommandSourceStack> promotion(PieceType type) {
        return Commands.literal(type.name().toLowerCase(Locale.ROOT)).executes(context -> move(context, type));
    }

    private static int move(CommandContext<CommandSourceStack> context, PieceType promotion) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        Square from = parse(StringArgumentType.getString(context, "from"));
        Square to = parse(StringArgumentType.getString(context, "to"));
        if (from != null && to != null && (MatchManager.move(player, new Move(from, to))
                || MatchManager.move(player, new Move(from, to, promotion)))) {
            return 1;
        }
        context.getSource().sendFailure(Component.translatable("commands.cobblemonchess.rejected"));
        return 0;
    }

    private static Square parse(String text) {
        if (text.length() != 2) {
            return null;
        }
        int file = Character.toLowerCase(text.charAt(0)) - 'a';
        int rank = text.charAt(1) - '1';
        return Square.inside(file, rank) ? new Square(file, rank) : null;
    }

    private static int stats(CommandSourceStack source, ServerPlayer player) {
        PlayerRecord record = ChessData.get(source.getServer()).record(player.getUUID());
        source.sendSuccess(() -> Component.translatable("commands.cobblemonchess.stats",
                player.getDisplayName(), record.wins(), record.losses(), record.draws(), record.rating()), false);
        return 1;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> view(String mode) {
        return Commands.literal(mode).executes(context -> {
            if (MatchManager.view(context.getSource().getPlayerOrException(), mode)) {
                return 1;
            }
            context.getSource().sendFailure(Component.translatable("commands.cobblemonchess.rejected"));
            return 0;
        });
    }

    private static int games(CommandSourceStack source) {
        var matches = MatchManager.activeMatches();
        if (matches.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("commands.cobblemonchess.games.empty"), false);
            return 0;
        }
        for (var match : matches) {
            String white = match.name(PieceColor.WHITE);
            Component watch = Component.translatable("commands.cobblemonchess.games.watch").withStyle(style ->
                    style.withColor(ChatFormatting.GREEN).withClickEvent(
                            new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/cobblemonchess spectate " + white)));
            source.sendSuccess(() -> Component.translatable("commands.cobblemonchess.games.entry", white,
                    match.name(PieceColor.BLACK)).append(" ").append(watch), false);
        }
        return matches.size();
    }

    private static int top(CommandSourceStack source) {
        var entries = ChessData.get(source.getServer()).allRecords().entrySet().stream()
                .sorted((first, second) -> Integer.compare(second.getValue().rating(), first.getValue().rating()))
                .limit(10).toList();
        if (entries.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("commands.cobblemonchess.top.empty"), false);
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.cobblemonchess.top.header"), false);
        int place = 1;
        for (var entry : entries) {
            String name = source.getServer().getProfileCache().get(entry.getKey())
                    .map(profile -> profile.getName()).orElse(entry.getKey().toString().substring(0, 8));
            PlayerRecord record = entry.getValue();
            int shown = place++;
            source.sendSuccess(() -> Component.translatable("commands.cobblemonchess.top.entry", shown, name,
                    record.rating(), record.wins(), record.losses(), record.draws()), false);
        }
        return entries.size();
    }

    private static int clean(CommandSourceStack source) {
        if (!MatchManager.activeMatches().isEmpty()) {
            source.sendFailure(Component.translatable("commands.cobblemonchess.clean.busy"));
            return 0;
        }
        MatchManager.recover(source.getServer());
        source.sendSuccess(() -> Component.translatable("commands.cobblemonchess.clean.done"), true);
        return 1;
    }

    private static int species(CommandSourceStack source) {
        PieceSpeciesResolver.repairAll();
        var lines = PieceSpeciesResolver.report();
        if (lines.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("commands.cobblemonchess.species.ok"), false);
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.cobblemonchess.species.header", lines.size()), false);
        lines.stream().limit(20).forEach(line -> source.sendSuccess(() -> Component.literal(line), false));
        return lines.size();
    }

    private static int reload(CommandSourceStack source) {
        ConfigManager.loadServer(source.getServer());
        PieceSpeciesResolver.clearReport();
        int repaired = PieceSpeciesResolver.repairAll();
        source.sendSuccess(() -> Component.translatable("commands.cobblemonchess.reload", repaired), true);
        return 1;
    }
}
