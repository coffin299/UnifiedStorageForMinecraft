package com.coffin299.unifiedstorage.client;

import com.coffin299.unifiedstorage.network.NetworkColor;
import com.coffin299.unifiedstorage.networkpacket.S2CNetworkOverlayPayload;
import com.coffin299.unifiedstorage.storage.DoubleChestNormalizer;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.HashSet;
import java.util.Set;

/**
 * 登録チェストへ薄い加算色を載せる。
 */
public final class NetworkOverlayRenderer {
    // 薄い加算用の強度
    private static final float ADDITIVE_STRENGTH = 0.22F;
    private static final RenderType ADDITIVE = OverlayRenderType.ADDITIVE;

    private NetworkOverlayRenderer() {
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || ClientNetworkOverlay.entries().isEmpty()) {
            return;
        }
        PoseStack poseStack = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(ADDITIVE);
        poseStack.pushPose();
        // カメラ相対座標へ移す
        poseStack.translate(-camera.x, -camera.y, -camera.z);
        // ラージチェストは左右を1回だけ描く
        Set<BlockPos> drawn = new HashSet<>();
        for (S2CNetworkOverlayPayload.Entry entry : ClientNetworkOverlay.entries()) {
            BlockPos pos = entry.pos();
            if (!minecraft.level.hasChunkAt(pos)) {
                continue;
            }
            BlockState state = minecraft.level.getBlockState(pos);
            if (!(state.getBlock() instanceof ChestBlock)) {
                continue;
            }
            BlockPos canonical = DoubleChestNormalizer.canonicalPos(minecraft.level, pos);
            if (!drawn.add(canonical)) {
                continue;
            }
            BlockPos other = pos;
            if (DoubleChestNormalizer.isDoubleChest(minecraft.level, pos)) {
                other = pos.relative(ChestBlock.getConnectedDirection(state));
            }
            if (camera.distanceToSqr(canonical.getX() + 0.5, canonical.getY() + 0.5, canonical.getZ() + 0.5) > 64.0 * 64.0) {
                continue;
            }
            drawChestBox(poseStack, consumer, pos, other, entry.color());
        }
        poseStack.popPose();
        buffers.endBatch(ADDITIVE);
    }

    private static void drawChestBox(PoseStack poseStack, VertexConsumer consumer, BlockPos pos, BlockPos other, int color) {
        // 単体は外周を少し内側へ寄せる
        float minX = Math.min(pos.getX(), other.getX()) + 0.061F;
        float minY = pos.getY() + 0.0F;
        float minZ = Math.min(pos.getZ(), other.getZ()) + 0.061F;
        float maxX = Math.max(pos.getX(), other.getX()) + 0.939F;
        float maxY = pos.getY() + 0.876F;
        float maxZ = Math.max(pos.getZ(), other.getZ()) + 0.939F;
        float r = NetworkColor.red(color) * ADDITIVE_STRENGTH;
        float g = NetworkColor.green(color) * ADDITIVE_STRENGTH;
        float b = NetworkColor.blue(color) * ADDITIVE_STRENGTH;
        PoseStack.Pose pose = poseStack.last();
        quad(consumer, pose, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ, r, g, b);
        quad(consumer, pose, minX, maxY, minZ, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, r, g, b);
        quad(consumer, pose, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ, maxX, minY, minZ, r, g, b);
        quad(consumer, pose, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, r, g, b);
        quad(consumer, pose, minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, r, g, b);
        quad(consumer, pose, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, maxX, minY, maxZ, r, g, b);
    }

    private static void quad(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float x4, float y4, float z4,
            float r, float g, float b
    ) {
        consumer.addVertex(pose, x1, y1, z1).setColor(r, g, b, 1.0F);
        consumer.addVertex(pose, x2, y2, z2).setColor(r, g, b, 1.0F);
        consumer.addVertex(pose, x3, y3, z3).setColor(r, g, b, 1.0F);
        consumer.addVertex(pose, x4, y4, z4).setColor(r, g, b, 1.0F);
    }

    /**
     * protected な RenderStateShard へアクセスするための入れ物。
     */
    private static final class OverlayRenderType extends RenderStateShard {
        private static final RenderType ADDITIVE = RenderType.create(
                "unifiedstorage_chest_additive",
                DefaultVertexFormat.POSITION_COLOR,
                VertexFormat.Mode.QUADS,
                256,
                false,
                true,
                RenderType.CompositeState.builder()
                        .setShaderState(POSITION_COLOR_SHADER)
                        .setTransparencyState(ADDITIVE_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .createCompositeState(false)
        );

        private OverlayRenderType(String name, Runnable setup, Runnable clear) {
            super(name, setup, clear);
        }
    }
}
