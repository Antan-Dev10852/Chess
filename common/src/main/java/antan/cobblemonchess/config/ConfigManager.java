package antan.cobblemonchess.config;

import antan.cobblemonchess.CobblemonChess;
import antan.cobblemonchess.piece.PieceSet;
import dev.architectury.platform.Platform;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.nio.file.Path;

public final class ConfigManager {
    private static final String SERVER_FILE = "server.json";
    private static final String WORLD_FILE = "cobblemonchess-server.json";
    private static final String PIECE_SETS_FILE = "piece_sets.json";
    private static final String BOARD_STYLES_FILE = "board_styles.json";
    private static final String CLIENT_FILE = "client.json";

    private static ServerConfig server = new ServerConfig();
    private static PieceSetsConfig pieceSets = new PieceSetsConfig();
    private static ClientConfig client = new ClientConfig();
    private static BoardStylesConfig boardStyles = new BoardStylesConfig();

    private ConfigManager() {
    }

    public static void loadServer(MinecraftServer minecraftServer) {
        Path worldFile = minecraftServer.getWorldPath(LevelResource.ROOT).resolve("serverconfig").resolve(WORLD_FILE);
        Path serverFile = Files.exists(worldFile) ? worldFile : directory().resolve(SERVER_FILE);
        server = JsonConfigFile.load(serverFile, ServerConfig.class, ServerConfig::new);
        pieceSets = JsonConfigFile.load(directory().resolve(PIECE_SETS_FILE), PieceSetsConfig.class, PieceSetsConfig::new);
        boardStyles = JsonConfigFile.load(directory().resolve(BOARD_STYLES_FILE), BoardStylesConfig.class, BoardStylesConfig::new);
        if (!pieceSets.sets.containsKey(server.pieces.activeSet)) {
            CobblemonChess.LOGGER.warn("Unknown piece set {}, using {}", server.pieces.activeSet, PieceSetsConfig.STANDARD_SET);
            server.pieces.activeSet = PieceSetsConfig.STANDARD_SET;
        }
    }

    public static void loadClient() {
        client = JsonConfigFile.load(directory().resolve(CLIENT_FILE), ClientConfig.class, ClientConfig::new);
    }

    public static void saveClient() {
        Path file = directory().resolve(CLIENT_FILE);
        if (JsonConfigFile.isReadable(file, ClientConfig.class)) {
            JsonConfigFile.save(file, client);
        }
    }

    public static ServerConfig server() {
        return server;
    }

    public static ClientConfig client() {
        return client;
    }

    public static PieceSetsConfig pieceSets() {
        return pieceSets;
    }

    public static PieceSet activePieceSet() {
        return pieceSets.sets.get(server.pieces.activeSet);
    }

    public static BoardStylesConfig boardStyles() {
        return boardStyles;
    }

    public static BoardStyle boardStyle(String name) {
        BoardStyle style = boardStyles.styles.get(name);
        return style != null ? style : DefaultBoardStyles.create(DefaultBoardStyles.DEFAULT);
    }

    public static PieceSet pieceSet(String name) {
        PieceSet set = pieceSets.sets.get(name);
        return set != null ? set : activePieceSet();
    }

    private static Path directory() {
        return Platform.getConfigFolder().resolve(CobblemonChess.MOD_ID);
    }
}
