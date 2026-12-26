package antan.cobblemonchess.arena;

import antan.cobblemonchess.CobblemonChess;
import antan.cobblemonchess.chess.PieceColor;
import antan.cobblemonchess.config.ConfigManager;
import antan.cobblemonchess.piece.PieceAppearance;
import antan.cobblemonchess.registry.ModItems;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.properties.UncatchableProperty;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class ChessPiece {
    public static final String TAG = "cobblemonchess_piece";
    private static final Set<UUID> LIVE = new HashSet<>();
    private static final double ARROW_GAP = 0.6;

    private final PieceColor color;
    private final PokemonEntity pokemon;
    private final Entity arrow;
    private final float yaw;

    private ChessPiece(PieceColor color, PokemonEntity pokemon, Entity arrow, float yaw) {
        this.color = color;
        this.pokemon = pokemon;
        this.arrow = arrow;
        this.yaw = yaw;
    }

    public static ChessPiece spawn(ServerLevel level, PieceAppearance appearance, PieceColor color, Vec3 position) {
        float yaw = color == PieceColor.WHITE ? 0.0F : 180.0F;
        ChessPiece piece = new ChessPiece(color, createPokemon(level, appearance),
                ConfigManager.server().arena.showArrows ? createArrow(level, color) : null, yaw);
        piece.moveTo(position);
        add(level, piece.pokemon);
        if (piece.arrow != null) {
            add(level, piece.arrow);
        }
        return piece;
    }

    public static boolean isOrphan(Entity entity) {
        return entity.getTags().contains(TAG) && !LIVE.contains(entity.getUUID());
    }

    public void cry() {
        pokemon.cry();
    }

    public PieceColor color() {
        return color;
    }

    public void setGlowing(boolean glowing) {
        pokemon.setGlowingTag(glowing);
    }

    public Vec3 position() {
        return pokemon.position();
    }

    public void moveTo(Vec3 position) {
        pokemon.moveTo(position.x, position.y, position.z, yaw, 0.0F);
        pokemon.setYBodyRot(yaw);
        pokemon.setYHeadRot(yaw);
        pokemon.setDeltaMovement(Vec3.ZERO);
        if (arrow != null) {
            double height = Math.max(1.0, pokemon.getBbHeight()) + ARROW_GAP;
            arrow.moveTo(position.x, position.y + height, position.z, 0.0F, 0.0F);
        }
    }

    public void discard() {
        remove(pokemon);
        if (arrow != null) {
            remove(arrow);
        }
    }

    private static PokemonEntity createPokemon(ServerLevel level, PieceAppearance appearance) {
        PokemonProperties properties = new PokemonProperties();
        properties.setSpecies(appearance.species);
        properties.setShiny(appearance.shiny);
        if (appearance.form != null && !appearance.form.isBlank()) {
            properties.setForm(appearance.form);
        }
        PokemonEntity entity = properties.createEntity(level);
        entity.getPokemon().setScaleModifier(appearance.scale);
        UncatchableProperty.INSTANCE.uncatchable().apply(entity.getPokemon());
        entity.getEntityData().set(PokemonEntity.getUNBATTLEABLE(), true);
        entity.getEntityData().set(PokemonEntity.getHIDE_LABEL(), true);
        entity.setNoAi(true);
        entity.setNoGravity(true);
        entity.setInvulnerable(true);
        entity.setPersistenceRequired();
        entity.addTag(TAG);
        return entity;
    }

    private static Entity createArrow(ServerLevel level, PieceColor color) {
        Entity arrow = EntityType.ITEM_DISPLAY.create(level);
        if (arrow == null) {
            CobblemonChess.LOGGER.warn("Could not create a side arrow");
            return null;
        }
        Item item = color == PieceColor.WHITE ? ModItems.ARROW_WHITE.get() : ModItems.ARROW_BLACK.get();
        CompoundTag stack = new CompoundTag();
        stack.putString("id", BuiltInRegistries.ITEM.getKey(item).toString());
        stack.putInt("count", 1);

        CompoundTag transformation = new CompoundTag();
        transformation.put("translation", floats(0.0F, 0.0F, 0.0F));
        transformation.put("left_rotation", floats(0.0F, 0.0F, 0.0F, 1.0F));
        transformation.put("scale", floats(0.6F, 0.6F, 0.6F));
        transformation.put("right_rotation", floats(0.0F, 0.0F, 0.0F, 1.0F));

        CompoundTag brightness = new CompoundTag();
        brightness.putInt("block", 15);
        brightness.putInt("sky", 15);

        CompoundTag data = new CompoundTag();
        data.put("item", stack);
        data.put("transformation", transformation);
        data.put("brightness", brightness);
        data.putString("billboard", "center");
        data.putInt("teleport_duration", 1);
        arrow.load(data);
        arrow.addTag(TAG);
        return arrow;
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float value : values) {
            list.add(FloatTag.valueOf(value));
        }
        return list;
    }

    private static void add(ServerLevel level, Entity entity) {
        LIVE.add(entity.getUUID());
        if (!level.addFreshEntity(entity)) {
            CobblemonChess.LOGGER.warn("Could not add chess piece entity {}", entity.getUUID());
        }
    }

    private static void remove(Entity entity) {
        LIVE.remove(entity.getUUID());
        entity.discard();
    }
}
