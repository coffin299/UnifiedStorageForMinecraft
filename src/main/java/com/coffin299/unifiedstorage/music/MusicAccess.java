package com.coffin299.unifiedstorage.music;

import com.coffin299.unifiedstorage.block.UnifiedChestMusicBlock;
import com.coffin299.unifiedstorage.menu.UnifiedChestMusicMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 音楽 GUI / アップロードの利用権限。
 */
public final class MusicAccess {
    private MusicAccess() {
    }

    public static boolean isAdmin(ServerPlayer player) {
        return player.hasPermissions(2);
    }

    public static boolean canUpload(ServerPlayer player) {
        if (!MusicConfig.enabled()) {
            return false;
        }
        return !MusicConfig.ADMIN_ONLY_UPLOAD.get() || isAdmin(player);
    }

    public static boolean canUse(ServerPlayer player, BlockPos pos) {
        if (!MusicConfig.enabled()) {
            return false;
        }
        if (!isNear(player, pos)) {
            return false;
        }
        BlockState state = player.level().getBlockState(pos);
        if (!(state.getBlock() instanceof UnifiedChestMusicBlock)) {
            return false;
        }
        return player.containerMenu instanceof UnifiedChestMusicMenu menu && menu.pos().equals(pos)
                || player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }

    public static boolean isNear(ServerPlayer player, BlockPos pos) {
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }

    public static boolean canUseOpenMenu(ServerPlayer player, BlockPos pos) {
        if (!canUse(player, pos)) {
            return false;
        }
        return player.containerMenu instanceof UnifiedChestMusicMenu menu && menu.pos().equals(pos);
    }
}
