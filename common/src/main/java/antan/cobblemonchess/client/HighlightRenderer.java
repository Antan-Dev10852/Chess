package antan.cobblemonchess.client;

import antan.cobblemonchess.CobblemonChess;
import antan.cobblemonchess.arena.ArenaBoard;
import antan.cobblemonchess.chess.Square;
import antan.cobblemonchess.config.ConfigManager;
import antan.cobblemonchess.network.BoardStatePayload;
import antan.cobblemonchess.network.MoveData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public final class HighlightRenderer {
    private static final ResourceLocation SELECTED = texture("selected");
    private static final ResourceLocation MOVE = texture("move");
    private static final ResourceLocation CAPTURE = texture("capture");
    private static final ResourceLocation LAST = texture("last");

    private HighlightRenderer() {
    }

    public static void render(PoseStack poseStack, Camera camera) {
        BoardStatePayload state = ClientMatch.state();
        if (!state.active()) {
            return;
        }
        ArenaBoard board = new ArenaBoard(0, state.origin(), state.squareSize());
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        Vec3 view = camera.getPosition();
        poseStack.pushPose();
        poseStack.translate(-view.x, -view.y, -view.z);
        if (state.lastFrom() >= 0 && state.lastTo() >= 0) {
            draw(poseStack, buffers, board, state.lastFrom(), LAST, 0.010F);
            draw(poseStack, buffers, board, state.lastTo(), LAST, 0.010F);
        }
        int selected = ClientMatch.selected();
        if (selected >= 0) {
            draw(poseStack, buffers, board, selected, SELECTED, 0.015F);
            if (ConfigManager.client().showLegalMoves) {
                for (MoveData move : ClientMatch.movesFrom(selected)) {
                    ResourceLocation texture = ClientMatch.occupied(Square.of(move.to())) ? CAPTURE : MOVE;
                    draw(poseStack, buffers, board, move.to(), texture, 0.020F);
                }
            }
        }
        poseStack.popPose();
        buffers.endBatch();
    }

    private static void draw(PoseStack poseStack, MultiBufferSource buffers, ArenaBoard board, int index,
                             ResourceLocation texture, float lift) {
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(texture));
        BlockPos corner = board.squareCorner(Square.of(index));
        PoseStack.Pose pose = poseStack.last();
        float y = corner.getY() + 1.0F + lift;
        for (int x = 0; x < board.squareSize(); x++) {
            for (int z = 0; z < board.squareSize(); z++) {
                float minX = corner.getX() + x;
                float minZ = corner.getZ() + z;
                vertex(consumer, pose, minX, y, minZ, 0.0F, 0.0F);
                vertex(consumer, pose, minX, y, minZ + 1.0F, 0.0F, 1.0F);
                vertex(consumer, pose, minX + 1.0F, y, minZ + 1.0F, 1.0F, 1.0F);
                vertex(consumer, pose, minX + 1.0F, y, minZ, 1.0F, 0.0F);
            }
        }
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float u, float v) {
        consumer.addVertex(pose, x, y, z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    private static ResourceLocation texture(String name) {
        return CobblemonChess.id("textures/world/" + name + ".png");
    }
}
