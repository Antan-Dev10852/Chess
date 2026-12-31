package antan.cobblemonchess.match;

import antan.cobblemonchess.network.ClockPresetIds;
import antan.cobblemonchess.chess.ChessClock;
import antan.cobblemonchess.chess.ChessGame;
import antan.cobblemonchess.chess.PieceColor;

import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class Match {
    private final UUID id = UUID.randomUUID();
    private final UUID white;
    private final UUID black;
    private final ChessGame game;
    private final ChessClock clock;
    private final Set<UUID> spectators = new LinkedHashSet<>();
    private final Map<PieceColor, String> names = new EnumMap<>(PieceColor.class);
    private final Map<PieceColor, String> pieceSets = new EnumMap<>(PieceColor.class);
    private String boardStyle = "classic";
    private boolean shiny;
    private String preset = ClockPresetIds.STANDARD;
    private long lastUpdateMillis;

    Match(UUID white, UUID black, ChessGame game, ChessClock clock, long nowMillis) {
        this.white = white;
        this.black = black;
        this.game = game;
        this.clock = clock;
        this.lastUpdateMillis = nowMillis;
    }

    public UUID id() {
        return id;
    }

    public UUID player(PieceColor color) {
        return color == PieceColor.WHITE ? white : black;
    }

    public Optional<PieceColor> colorOf(UUID playerId) {
        if (white.equals(playerId)) {
            return Optional.of(PieceColor.WHITE);
        }
        return black.equals(playerId) ? Optional.of(PieceColor.BLACK) : Optional.empty();
    }

    public Set<UUID> spectators() {
        return Set.copyOf(spectators);
    }

    void addSpectator(UUID playerId) {
        spectators.add(playerId);
    }

    void removeSpectator(UUID playerId) {
        spectators.remove(playerId);
    }

    public String name(PieceColor color) {
        return names.getOrDefault(color, "");
    }

    void setName(PieceColor color, String name) {
        names.put(color, name);
    }

    public String pieceSet(PieceColor color) {
        return pieceSets.getOrDefault(color, "");
    }

    void setPieceSet(PieceColor color, String name) {
        pieceSets.put(color, name);
    }

    public String boardStyle() {
        return boardStyle;
    }

    void setBoardStyle(String boardStyle) {
        this.boardStyle = boardStyle;
    }

    public boolean shiny() {
        return shiny;
    }

    void setShiny(boolean shiny) {
        this.shiny = shiny;
    }

    public String preset() {
        return preset;
    }

    void setPreset(String preset) {
        this.preset = preset;
    }

    public ChessGame game() {
        return game;
    }

    public Optional<ChessClock> clock() {
        return Optional.ofNullable(clock);
    }

    void updateClock(long nowMillis) {
        long elapsed = nowMillis - lastUpdateMillis;
        lastUpdateMillis = nowMillis;
        if (clock == null || game.isOver()) {
            return;
        }
        clock.advance(elapsed);
        if (clock.isExpired()) {
            game.timeout(clock.running());
        }
    }
}
