package com.coffin299.unifiedstorage.music.packet;

import com.coffin299.unifiedstorage.client.UnifiedChestMusicScreen;
import com.coffin299.unifiedstorage.client.music.ClientMusicState;
import com.coffin299.unifiedstorage.client.music.ClientPlayback;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 音楽 S2C 処理。
 */
public final class MusicClientHandler {
    private MusicClientHandler() {
    }

    public static void handleProgress(S2CUploadProgressPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientMusicState.acceptProgress(payload));
    }

    public static void handleResult(S2CUploadResultPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientMusicState.acceptResult(payload));
    }

    public static void handleLibrary(S2CLibraryPagePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ClientMusicState.acceptLibrary(payload);
            // 管理者フラグ到着後に削除ボタンを出すため GUI を組み直す
            if (Minecraft.getInstance().screen instanceof UnifiedChestMusicScreen screen) {
                screen.onLibraryUpdated();
            }
        });
    }

    public static void handlePlaybackStart(S2CPlaybackStartPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPlayback.start(payload));
    }

    public static void handlePlaybackStop(S2CPlaybackStopPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPlayback.stop(payload.sessionId()));
    }

    public static void handlePlaybackPause(S2CPlaybackPausePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPlayback.pause(payload.sessionId()));
    }

    public static void handlePlaybackResume(S2CPlaybackResumePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPlayback.resume(payload.sessionId(), payload.sampleIndex()));
    }

    public static void handlePlaybackSync(S2CPlaybackSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPlayback.sync(payload.sessionId(), payload.sampleIndex()));
    }

    public static void handleAudioChunk(S2CAudioChunkPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPlayback.acceptChunk(payload));
    }

    public static void handleBuffer(S2CBufferStatusPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPlayback.bufferStatus(payload));
    }

    public static void handleJoin(S2CListenerJoinPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPlayback.listenerJoin(payload));
    }

    public static void handleLeave(S2CListenerLeavePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPlayback.listenerLeave(payload));
    }
}
