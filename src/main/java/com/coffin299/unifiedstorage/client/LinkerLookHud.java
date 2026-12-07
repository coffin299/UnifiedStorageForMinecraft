package com.coffin299.unifiedstorage.client;

import com.coffin299.unifiedstorage.item.StorageLinkerItem;
import com.coffin299.unifiedstorage.networkpacket.S2CNetworkOverlayPayload;
import com.coffin299.unifiedstorage.storage.DoubleChestNormalizer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Linker 所持中に、照準ブロックの所属ネットワークを出す。
 */
public final class LinkerLookHud {
    private LinkerLookHud() {
    }

    public static void render(GuiGraphics graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        // GUI 中やプレイヤー不在では出さない
        if (player == null || minecraft.level == null || minecraft.screen != null || minecraft.options.hideGui) {
            return;
        }
        if (!holdingLinker(player)) {
            return;
        }
        HitResult hit = minecraft.hitResult;
        // ブロック以外を見ているときは出さない
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockPos pos = blockHit.getBlockPos();
        S2CNetworkOverlayPayload.Membership membership = ClientNetworkOverlay.find(pos);
        if (membership == null && minecraft.level.hasChunkAt(pos)) {
            // ダブルチェストは正規座標でも探す
            BlockPos canonical = DoubleChestNormalizer.canonicalPos(minecraft.level, pos);
            membership = ClientNetworkOverlay.find(canonical);
        }
        String networkName = membership == null ? "NONE" : membership.name();
        int color = membership == null ? 0xFFB0B0B0 : 0xFF000000 | membership.color();
        Component text = Component.translatable("hud.unifiedstorage.linker.network", networkName);
        int x = (graphics.guiWidth() - minecraft.font.width(text)) / 2;
        int y = graphics.guiHeight() / 2 + 12;
        // クロスヘア直下へ所属名を出す
        graphics.drawString(minecraft.font, text, x, y, color, true);
    }

    private static boolean holdingLinker(Player player) {
        // メインハンドかオフハンドのどちらかに Linker があれば表示する
        return player.getMainHandItem().getItem() instanceof StorageLinkerItem
                || player.getOffhandItem().getItem() instanceof StorageLinkerItem;
    }
}
