package com.coffin299.unifiedstorage.client;

import com.coffin299.unifiedstorage.network.NetworkColor;
import com.coffin299.unifiedstorage.networkpacket.S2CNetworkOverlayPayload;
import com.coffin299.unifiedstorage.storage.DoubleChestNormalizer;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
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
 * 登録チェストの元テクスチャへ識別色を乗算する。
 */
public final class NetworkOverlayRenderer {
    // 白へ寄せて木目を残す乗算強度
    private static final float MULTIPLY_STRENGTH = 0.55F;
    // チェスト外形より少し外側へ出し、面の重なりを避ける
    private static final float OUTER_EXPAND = 0.004F;
    private static final RenderType MULTIPLY = OverlayRenderType.MULTIPLY;

    private NetworkOverlayRenderer() {
    }

    public static void render(RenderLevelStageEvent event) {
        // チェスト描画直後に重ね、半透明パスとの前後関係を安定させる
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || ClientNetworkOverlay.entries().isEmpty()) {
            return;
        }
        PoseStack poseStack = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(MULTIPLY);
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
            // 所属が外れた座標は、古い一覧が残っていても塗らない
            if (ClientNetworkOverlay.find(pos) == null
                    && ClientNetworkOverlay.find(DoubleChestNormalizer.canonicalPos(minecraft.level, pos)) == null) {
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
        buffers.endBatch(MULTIPLY);
    }

    private static void drawChestBox(PoseStack poseStack, VertexConsumer consumer, BlockPos pos, BlockPos other, int color) {
        // バニラチェストは 1px 内側。その外側へ少し広げて元面を覆う
        float inset = 0.0625F - OUTER_EXPAND;
        float minX = Math.min(pos.getX(), other.getX()) + inset;
        float minY = pos.getY();
        float minZ = Math.min(pos.getZ(), other.getZ()) + inset;
        float maxX = Math.max(pos.getX(), other.getX()) + 1.0F - inset;
        float maxY = pos.getY() + 0.875F + OUTER_EXPAND;
        float maxZ = Math.max(pos.getZ(), other.getZ()) + 1.0F - inset;
        // 白と識別色を混ぜ、乗算後も木目が残るようにする
        float r = mixWhite(NetworkColor.red(color));
        float g = mixWhite(NetworkColor.green(color));
        float b = mixWhite(NetworkColor.blue(color));
        PoseStack.Pose pose = poseStack.last();
        quad(consumer, pose, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ, r, g, b);
        quad(consumer, pose, minX, maxY, minZ, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, r, g, b);
        quad(consumer, pose, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ, maxX, minY, minZ, r, g, b);
        quad(consumer, pose, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, r, g, b);
        quad(consumer, pose, minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, r, g, b);
        quad(consumer, pose, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, maxX, minY, maxZ, r, g, b);
    }

    private static float mixWhite(float channel) {
        // 1 に近いほど元テクスチャを残す
        return 1.0F - MULTIPLY_STRENGTH + channel * MULTIPLY_STRENGTH;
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
        // 既に描いたチェスト色へ識別色を掛ける
        private static final TransparencyStateShard MULTIPLY_TRANSPARENCY = new TransparencyStateShard(
                "unifiedstorage_multiply_transparency",
                () -> {
                    RenderSystem.enableBlend();
                    RenderSystem.blendFunc(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ZERO);
                },
                () -> {
                    RenderSystem.disableBlend();
                    RenderSystem.defaultBlendFunc();
                }
        );

        private static final RenderType MULTIPLY = RenderType.create(
                "unifiedstorage_chest_multiply",
                DefaultVertexFormat.POSITION_COLOR,
                VertexFormat.Mode.QUADS,
                256,
                false,
                false,
                RenderType.CompositeState.builder()
                        .setShaderState(POSITION_COLOR_SHADER)
                        .setTransparencyState(MULTIPLY_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setLayeringState(POLYGON_OFFSET_LAYERING)
                        .createCompositeState(false)
        );

        private OverlayRenderType(String name, Runnable setup, Runnable clear) {
            super(name, setup, clear);
        }
    }
}
