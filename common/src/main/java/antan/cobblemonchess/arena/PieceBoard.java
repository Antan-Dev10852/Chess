package antan.cobblemonchess.arena;

import antan.cobblemonchess.chess.ChessGame;
import antan.cobblemonchess.chess.GameEndReason;
import antan.cobblemonchess.chess.GameResult;
import antan.cobblemonchess.chess.MoveResult;
import antan.cobblemonchess.chess.Piece;
import antan.cobblemonchess.chess.PieceColor;
import antan.cobblemonchess.chess.PieceType;
import antan.cobblemonchess.chess.Position;
import antan.cobblemonchess.chess.Square;
import antan.cobblemonchess.config.ConfigManager;
import antan.cobblemonchess.piece.PieceAppearance;
import antan.cobblemonchess.piece.PieceSet;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class PieceBoard {
    private static final int AMBIENT_INTERVAL = 20 * 12;
    private final ServerLevel level;
    private final ArenaBoard board;
    private final PieceSet whiteSet;
    private final PieceSet blackSet;
    private final boolean shiny;
    private final Map<Square, ChessPiece> pieces = new HashMap<>();
    private final List<Motion> motions = new ArrayList<>();
    private PieceColor glowSide;
    private Square glowKing;
    private boolean mateSoundPending;
    private boolean mateSounded;
    private boolean checkPending;
    private String ambient = "";
    private int ambientTicks;
    private final Map<PieceColor, ParticleOptions> trails = new java.util.EnumMap<>(PieceColor.class);

    public PieceBoard(ServerLevel level, ArenaBoard board, PieceSet whiteSet, PieceSet blackSet, boolean shiny) {
        this.shiny = shiny;
        this.level = level;
        this.board = board;
        this.whiteSet = whiteSet;
        this.blackSet = blackSet;
    }

    public void setAmbient(String sound) {
        this.ambient = sound == null ? "" : sound;
    }

    public void setTrail(PieceColor color, String particle) {
        if (particle == null || particle.isBlank()) {
            trails.remove(color);
            return;
        }
        Optional.ofNullable(ResourceLocation.tryParse(particle))
                .flatMap(BuiltInRegistries.PARTICLE_TYPE::getOptional)
                .filter(type -> type instanceof SimpleParticleType)
                .ifPresent(type -> trails.put(color, (SimpleParticleType) type));
    }

    private void play(String id, float volume) {
        if (id == null || id.isBlank()) {
            return;
        }
        Optional.ofNullable(ResourceLocation.tryParse(id)).flatMap(BuiltInRegistries.SOUND_EVENT::getOptional)
                .ifPresent(sound -> {
                    Vec3 center = board.center();
                    level.playSound(null, center.x, center.y + 2.0, center.z, sound, SoundSource.NEUTRAL, volume, 1.0F);
                });
    }

    public void populate(Position position) {
        for (int index = 0; index < Square.COUNT; index++) {
            Square square = Square.of(index);
            position.pieceAt(square).ifPresent(piece -> spawn(square, piece.type(), piece.color()));
        }
    }

    public void apply(MoveResult result, Position position) {
        finishMotions();
        if (!pieces.containsKey(result.move().from())) {
            clear();
            populate(position);
            return;
        }
        ChessPiece victim = result.isCapture() ? pieces.remove(result.capturedSquare()) : null;
        Piece mover = result.piece();
        double arc = mover.type() == PieceType.KNIGHT ? board.squareSize() : 0.0;
        start(result.move().from(), result.move().to(), arc, victim, result.move().promotion(), mover.color());
        if (result.isCastling()) {
            start(result.rookFrom(), result.rookTo(), board.squareSize(), null, null, mover.color());
            play(ConfigManager.server().arena.castleSound, 1.0F);
        }
        checkPending = result.check();
    }

    public void reset(ChessGame game) {
        clear();
        populate(game.position());
        refresh(game);
    }

    public void refresh(ChessGame game) {
        Position position = game.position();
        Optional<GameResult> result = game.result();
        if (!ConfigManager.server().arena.glowPieces) {
            glowSide = null;
            glowKing = null;
        } else if (result.isEmpty()) {
            glowSide = position.sideToMove();
            glowKing = null;
        } else {
            glowSide = null;
            glowKing = result.get().reason() == GameEndReason.CHECKMATE
                    ? position.kingSquare(result.get().winner().orElseThrow().opposite())
                    : null;
        }
        pieces.forEach((square, piece) -> piece.setGlowing(shouldGlow(square, piece)));
        if (result.isPresent() && result.get().reason() == GameEndReason.CHECKMATE && !mateSounded) {
            mateSoundPending = true;
            mateSounded = true;
            checkPending = false;
        }
    }

    private boolean shouldGlow(Square square, ChessPiece piece) {
        if (glowKing != null) {
            return square.equals(glowKing);
        }
        return glowSide != null && piece.color() == glowSide;
    }

    private void playMateSound() {
        Vec3 center = board.center();
        SoundEvent sound = Optional.ofNullable(ResourceLocation.tryParse(ConfigManager.server().arena.checkmateSound))
                .flatMap(BuiltInRegistries.SOUND_EVENT::getOptional)
                .orElse(SoundEvents.LIGHTNING_BOLT_THUNDER);
        level.playSound(null, center.x, center.y + 2.0, center.z, sound, SoundSource.NEUTRAL, 4.0F, 1.0F);
    }

    public void tick() {
        if (ConfigManager.server().arena.ambientSounds && !ambient.isEmpty() && ++ambientTicks >= AMBIENT_INTERVAL) {
            ambientTicks = 0;
            play(ambient, 0.5F);
        }
        if (checkPending && motions.isEmpty()) {
            checkPending = false;
            play(ConfigManager.server().arena.checkSound, 1.5F);
        }
        if (mateSoundPending && motions.isEmpty()) {
            mateSoundPending = false;
            playMateSound();
        }
        motions.removeIf(motion -> {
            motion.elapsed++;
            double progress = Math.min(1.0, (double) motion.elapsed / motion.duration);
            Vec3 point = motion.from.lerp(motion.to, progress)
                    .add(0.0, Math.sin(Math.PI * progress) * motion.arc, 0.0);
            motion.piece.moveTo(point);
            ParticleOptions trail = trails.get(motion.color);
            if (trail != null && ConfigManager.server().arena.trailParticles && motion.elapsed % 2 == 0) {
                level.sendParticles(trail, point.x, point.y + 0.8, point.z, 2, 0.15, 0.2, 0.15, 0.01);
            }
            if (progress < 1.0) {
                return false;
            }
            complete(motion);
            return true;
        });
    }

    public void clear() {
        motions.forEach(motion -> {
            if (motion.victim != null) {
                motion.victim.discard();
            }
        });
        motions.clear();
        pieces.values().forEach(ChessPiece::discard);
        pieces.clear();
    }

    private void start(Square from, Square to, double arc, ChessPiece victim, PieceType promotion, PieceColor color) {
        ChessPiece piece = pieces.remove(from);
        if (piece == null) {
            return;
        }
        if (victim != null && pieces.containsKey(to)) {
            pieces.remove(to).discard();
        }
        pieces.put(to, piece);
        motions.add(new Motion(piece, to, piece.position(), board.squareCenter(to),
                ConfigManager.server().arena.moveTicks, arc, victim, promotion, color));
    }

    private void finishMotions() {
        motions.forEach(motion -> {
            motion.piece.moveTo(motion.to);
            complete(motion);
        });
        motions.clear();
    }

    private void complete(Motion motion) {
        if (motion.victim != null) {
            Vec3 spot = motion.to;
            motion.victim.discard();
            level.sendParticles(ParticleTypes.POOF, spot.x, spot.y + 0.8, spot.z, 25, 0.4, 0.5, 0.4, 0.05);
            level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.PLAYER_ATTACK_STRONG,
                    SoundSource.NEUTRAL, 1.0F, 1.0F);
            if (ConfigManager.server().arena.captureCry) {
                motion.piece.cry();
            }
        }
        if (motion.promotion != null) {
            motion.piece.discard();
            spawn(motion.square, motion.promotion, motion.color);
            level.sendParticles(ParticleTypes.END_ROD, motion.to.x, motion.to.y + 1.0, motion.to.z,
                    30, 0.4, 0.6, 0.4, 0.05);
            play(ConfigManager.server().arena.promoteSound, 1.0F);
        }
    }

    private void spawn(Square square, PieceType type, PieceColor color) {
        PieceSet set = color == PieceColor.WHITE ? whiteSet : blackSet;
        PieceAppearance source = set.side(color).get(type);
        PieceAppearance appearance = new PieceAppearance(source.species, source.scale);
        appearance.shiny = shiny || source.shiny;
        appearance.form = source.form;
        ChessPiece piece = ChessPiece.spawn(level, appearance, color, board.squareCenter(square));
        piece.setGlowing(shouldGlow(square, piece));
        pieces.put(square, piece);
    }

    private static final class Motion {
        private final ChessPiece piece;
        private final Square square;
        private final Vec3 from;
        private final Vec3 to;
        private final int duration;
        private final double arc;
        private final ChessPiece victim;
        private final PieceType promotion;
        private final PieceColor color;
        private int elapsed;

        private Motion(ChessPiece piece, Square square, Vec3 from, Vec3 to, int duration, double arc,
                       ChessPiece victim, PieceType promotion, PieceColor color) {
            this.piece = piece;
            this.square = square;
            this.from = from;
            this.to = to;
            this.duration = duration;
            this.arc = arc;
            this.victim = victim;
            this.promotion = promotion;
            this.color = color;
        }
    }
}
