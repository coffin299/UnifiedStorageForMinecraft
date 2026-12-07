package com.coffin299.unifiedstorage.network;

import com.coffin299.unifiedstorage.UnifiedStorage;
import com.coffin299.unifiedstorage.storage.StorageNameService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;

/**
 * ログインや次元移動時にオーバーレイを同期する。
 */
@EventBusSubscriber(modid = UnifiedStorage.MOD_ID)
public final class NetworkEvents {
    private NetworkEvents() {
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            NetworkOverlayService.sync(player);
            // 既に登録済みのストレージへ、読み込み済み分だけ名前を付ける
            StorageNameService.applyLoaded(player.serverLevel());
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            NetworkOverlayService.sync(player);
            StorageNameService.applyLoaded(player.serverLevel());
        }
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            NetworkOverlayService.sync(player);
            StorageNameService.applyLoaded(player.serverLevel());
        }
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        // 未ロードだったストレージは、チャンクが読まれた時点で名前を付ける
        if (event.getLevel() instanceof ServerLevel level) {
            StorageNameService.applyChunk(level, event.getChunk().getPos());
        }
    }
}
