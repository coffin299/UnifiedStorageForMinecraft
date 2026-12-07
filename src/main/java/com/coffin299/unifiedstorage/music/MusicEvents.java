package com.coffin299.unifiedstorage.music;

import com.coffin299.unifiedstorage.UnifiedStorage;
import com.coffin299.unifiedstorage.music.audio.FfmpegSupport;
import com.coffin299.unifiedstorage.music.playback.PlaybackManager;
import com.coffin299.unifiedstorage.music.upload.UploadManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * 音楽サブシステムのサーバーイベント。ストレージ処理には触れない。
 */
@EventBusSubscriber(modid = UnifiedStorage.MOD_ID)
public final class MusicEvents {
    private MusicEvents() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        MusicLibrary.get().load();
        FfmpegSupport.available();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        UploadManager.tick();
        PlaybackManager.tick(event.getServer());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            UploadManager.cancelPlayer(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk chunk) {
            PlaybackManager.scanChunk(level, chunk);
        }
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            PlaybackManager.unloadChunk(level, event.getChunk().getPos());
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getState().is(Blocks.JUKEBOX)) {
            PlaybackManager.untrackJukebox(level, event.getPos());
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getPlacedBlock().is(Blocks.JUKEBOX)) {
            PlaybackManager.trackJukebox(level, event.getPos());
        }
    }

    @SubscribeEvent(receiveCanceled = true)
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel() instanceof ServerLevel level && level.getBlockState(event.getPos()).is(Blocks.JUKEBOX)) {
            PlaybackManager.trackJukebox(level, event.getPos());
            if (level.getBlockEntity(event.getPos()) instanceof JukeboxBlockEntity) {
                PlaybackManager.trackJukebox(level, event.getPos());
            }
        }
    }
}
