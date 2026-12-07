package com.coffin299.unifiedstorage.music.playback;

import com.coffin299.unifiedstorage.music.audio.DecodedAudio;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Jukebox ごとの再生セッション。音源は一度だけ展開する。
 */
public final class PlaybackSession {
    public final UUID sessionId;
    public final ResourceKey<Level> dimension;
    public BlockPos jukeboxPos;
    public final UUID trackId;
    public final DecodedAudio audio;
    public final Set<UUID> listeners = new HashSet<>();
    public int sampleIndex;
    // クライアントへ送り済みの interleaved sample 位置。重複送信を防ぐ
    public int sentSampleIndex;
    public int sequence;
    public boolean playing = true;
    public boolean paused;
    public long startedAtMs;
    // Sophisticated Backpacks 連携。未使用時は null
    public final UUID storageUuid;
    // -1 はブロック設置。それ以外は追従エンティティ
    public int entityId;
    public final Runnable finishedCallback;

    public PlaybackSession(UUID sessionId, ResourceKey<Level> dimension, BlockPos jukeboxPos, UUID trackId, DecodedAudio audio) {
        this(sessionId, dimension, jukeboxPos, trackId, audio, null, -1, null);
    }

    public PlaybackSession(
            UUID sessionId,
            ResourceKey<Level> dimension,
            BlockPos jukeboxPos,
            UUID trackId,
            DecodedAudio audio,
            UUID storageUuid,
            int entityId,
            Runnable finishedCallback
    ) {
        this.sessionId = sessionId;
        this.dimension = dimension;
        this.jukeboxPos = jukeboxPos;
        this.trackId = trackId;
        this.audio = audio;
        this.startedAtMs = System.currentTimeMillis();
        this.storageUuid = storageUuid;
        this.entityId = entityId;
        this.finishedCallback = finishedCallback;
    }

    public int totalSamples() {
        return this.audio.samples().length;
    }
}
