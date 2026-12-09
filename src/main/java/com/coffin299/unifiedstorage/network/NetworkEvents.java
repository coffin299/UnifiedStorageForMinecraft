package com.coffin299.unifiedstorage.network;

import com.coffin299.unifiedstorage.UnifiedStorage;
import com.coffin299.unifiedstorage.storage.StorageLinkService;
import com.coffin299.unifiedstorage.storage.StorageNameService;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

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
            // 消えた登録を外してから、正しい色を送る
            StorageLinkService.dropMissingLoaded(player.serverLevel());
            NetworkOverlayService.sync(player);
            // 既に登録済みのストレージへ、読み込み済み分だけ名前を付ける
            StorageNameService.applyLoaded(player.serverLevel());
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            StorageLinkService.dropMissingLoaded(player.serverLevel());
            NetworkOverlayService.sync(player);
            StorageNameService.applyLoaded(player.serverLevel());
        }
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            StorageLinkService.dropMissingLoaded(player.serverLevel());
            NetworkOverlayService.sync(player);
            StorageNameService.applyLoaded(player.serverLevel());
        }
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        // 未ロードだったストレージは、チャンクが読まれた時点で名前を付ける
        if (event.getLevel() instanceof ServerLevel level) {
            ChunkPos chunkPos = event.getChunk().getPos();
            if (!level.getServer().isSameThread()) {
                // チャンクのイベントスレッドから SavedData / LinkedHashMap を触らない。
                level.getServer().execute(() -> processChunkLoad(level, chunkPos));
                return;
            }
            processChunkLoad(level, chunkPos);
        }
    }

    private static void processChunkLoad(ServerLevel level, ChunkPos chunkPos) {
        StorageNameService.applyChunk(level, chunkPos);
        // 読込時点で消えていた登録だけ外し、変わったときだけ色を送り直す
        if (StorageLinkService.dropMissingLoaded(level)) {
            NetworkOverlayService.syncDimension(level);
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        // 壊れる前に登録を外し、同じ座標へ置き直した箱へ色を残さない
        if (event.getLevel() instanceof ServerLevel level) {
            StorageLinkService.onImminentBreak(level, event.getPos());
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        // 爆発で消える登録ストレージも、壊れる前に外す
        for (BlockPos pos : event.getAffectedBlocks()) {
            StorageLinkService.onImminentBreak(level, pos);
        }
    }

    @SubscribeEvent
    public static void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        // コマンド置換など、破壊イベントを通らない消失も後から外す
        if (event.getLevel() instanceof ServerLevel level) {
            StorageLinkService.onBlockChanged(level, event.getPos());
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        // Repair stale registrations from block changes that bypass BreakEvent/neighbor notifications.
        if (event.getServer().getTickCount() % 20 != 0) {
            return;
        }
        for (net.minecraft.server.level.ServerLevel level : event.getServer().getAllLevels()) {
            if (StorageLinkService.dropMissingLoaded(level)) {
                NetworkOverlayService.syncDimension(level);
            }
        }
    }
}
