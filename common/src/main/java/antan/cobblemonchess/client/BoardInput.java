package antan.cobblemonchess.client;

import antan.cobblemonchess.arena.ArenaBoard;
import antan.cobblemonchess.chess.Square;
import antan.cobblemonchess.client.screen.PromotionScreen;
import antan.cobblemonchess.config.ConfigManager;
import antan.cobblemonchess.network.BoardStatePayload;
import antan.cobblemonchess.network.MoveData;
import antan.cobblemonchess.network.MovePayload;
import dev.architectury.event.EventResult;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Optional;

final class BoardInput {
    private static final double RAY_LENGTH = 128.0;
    private static final double PIECE_HEIGHT = 3.2;
    private static final double BOARD_PICK_RADIUS = 2.5;

    private BoardInput() {
    }

    static EventResult click(Minecraft client, int button, int action) {
        if (action != GLFW.GLFW_PRESS || client.screen != null || client.player == null || !ClientMatch.isPlaying()) {
            return EventResult.pass();
        }
        if (!client.options.keyUse.matchesMouse(button) && !client.options.keyAttack.matchesMouse(button)) {
            return EventResult.pass();
        }
        if (!ClientMatch.isMyTurn()) {
            hint(client, "not_your_turn");
        } else {
            Optional<Square> square = target(client);
            if (client.options.keyUse.matchesMouse(button)) {
                select(client, square.orElse(null));
            } else if (square.isPresent()) {
                move(client, square.get());
            }
        }
        return EventResult.interruptFalse();
    }

    private static void hint(Minecraft client, String key) {
        client.player.displayClientMessage(Component.translatable("hud.cobblemonchess.hint." + key), true);
    }

    private static void select(Minecraft client, Square square) {
        if (square == null) {
            hint(client, "no_target");
        } else if (ClientMatch.movesFrom(square.index()).isEmpty()) {
            hint(client, "no_moves");
        }
        if (square != null && !ClientMatch.movesFrom(square.index()).isEmpty() && ClientMatch.selected() != square.index()) {
            ClientMatch.select(square.index());
            click(client, 1.0F);
        } else {
            ClientMatch.select(-1);
        }
    }

    private static void move(Minecraft client, Square square) {
        int selected = ClientMatch.selected();
        List<MoveData> matching = ClientMatch.movesFrom(selected).stream()
                .filter(move -> move.to() == square.index())
                .toList();
        if (matching.size() > 1) {
            client.setScreen(new PromotionScreen(matching));
        } else if (matching.size() == 1) {
            NetworkManager.sendToServer(new MovePayload(matching.getFirst()));
            ClientMatch.select(-1);
            click(client, 1.2F);
        } else {
            hint(client, selected < 0 ? "select_first" : "illegal");
        }
    }

    private static void click(Minecraft client, float pitch) {
        float volume = ConfigManager.client().effectsVolume;
        client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), pitch, volume));
    }

    private static Optional<Square> target(Minecraft client) {
        BoardStatePayload state = ClientMatch.state();
        ArenaBoard board = new ArenaBoard(0, state.origin(), state.squareSize());
        Vec3 start = client.player.getEyePosition();
        Vec3 direction = client.player.getViewVector(1.0F);
        Vec3 end = start.add(direction.scale(RAY_LENGTH));
        double half = state.squareSize() / 2.0;
        Square piece = null;
        double pieceDistance = Double.MAX_VALUE;
        for (int index = 0; index < Square.COUNT; index++) {
            Square square = Square.of(index);
            if (!ClientMatch.occupied(square)) {
                continue;
            }
            Vec3 center = board.squareCenter(square);
            AABB box = new AABB(center.x - half, center.y - 0.05, center.z - half,
                    center.x + half, center.y + PIECE_HEIGHT, center.z + half);
            Optional<Vec3> hit = box.clip(start, end);
            if (hit.isPresent() && start.distanceToSqr(hit.get()) < pieceDistance) {
                pieceDistance = start.distanceToSqr(hit.get());
                piece = square;
            }
        }
        if (piece != null) {
            return Optional.of(piece);
        }
        Square floor = floorSquare(board, state.squareSize(), start, direction);
        if (floor != null) {
            return Optional.of(floor);
        }
        return nearestToRay(board, start, direction);
    }

    private static Square floorSquare(ArenaBoard board, int size, Vec3 start, Vec3 direction) {
        double floorY = board.squareCenter(new Square(0, 0)).y;
        if (direction.y >= -1.0E-4 || start.y <= floorY) {
            return null;
        }
        double distance = (floorY - start.y) / direction.y;
        double x = start.x + direction.x * distance;
        double z = start.z + direction.z * distance;
        for (int index = 0; index < Square.COUNT; index++) {
            Square square = Square.of(index);
            BlockPos corner = board.squareCorner(square);
            if (x >= corner.getX() && x < corner.getX() + size && z >= corner.getZ() && z < corner.getZ() + size) {
                return square;
            }
        }
        return null;
    }

    private static Optional<Square> nearestToRay(ArenaBoard board, Vec3 start, Vec3 direction) {
        Square best = null;
        double bestDistance = BOARD_PICK_RADIUS * BOARD_PICK_RADIUS;
        for (int index = 0; index < Square.COUNT; index++) {
            Square square = Square.of(index);
            Vec3 center = board.squareCenter(square);
            Vec3 toCenter = center.subtract(start);
            double along = toCenter.dot(direction);
            if (along <= 0.0) {
                continue;
            }
            double distance = toCenter.subtract(direction.scale(along)).lengthSqr();
            if (distance < bestDistance) {
                bestDistance = distance;
                best = square;
            }
        }
        return Optional.ofNullable(best);
    }
}
