package com.coffin299.unifiedstorage.networkpacket;

import com.coffin299.unifiedstorage.music.packet.C2SDiscCreatePayload;
import com.coffin299.unifiedstorage.music.packet.C2SLibraryQueryPayload;
import com.coffin299.unifiedstorage.music.packet.C2STrackDeletePayload;
import com.coffin299.unifiedstorage.music.packet.C2STrackEditPayload;
import com.coffin299.unifiedstorage.music.packet.C2SUploadCancelPayload;
import com.coffin299.unifiedstorage.music.packet.C2SUploadChunkPayload;
import com.coffin299.unifiedstorage.music.packet.C2SUploadFinishPayload;
import com.coffin299.unifiedstorage.music.packet.C2SUploadStartPayload;
import com.coffin299.unifiedstorage.music.packet.MusicClientHandler;
import com.coffin299.unifiedstorage.music.packet.MusicServerHandler;
import com.coffin299.unifiedstorage.music.packet.S2CAudioChunkPayload;
import com.coffin299.unifiedstorage.music.packet.S2CBufferStatusPayload;
import com.coffin299.unifiedstorage.music.packet.S2CLibraryPagePayload;
import com.coffin299.unifiedstorage.music.packet.S2CListenerJoinPayload;
import com.coffin299.unifiedstorage.music.packet.S2CListenerLeavePayload;
import com.coffin299.unifiedstorage.music.packet.S2CPlaybackPausePayload;
import com.coffin299.unifiedstorage.music.packet.S2CPlaybackResumePayload;
import com.coffin299.unifiedstorage.music.packet.S2CPlaybackStartPayload;
import com.coffin299.unifiedstorage.music.packet.S2CPlaybackStopPayload;
import com.coffin299.unifiedstorage.music.packet.S2CPlaybackSyncPayload;
import com.coffin299.unifiedstorage.music.packet.S2CUploadProgressPayload;
import com.coffin299.unifiedstorage.music.packet.S2CUploadResultPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Payload 登録。
 */
public final class ModPayloads {
    private ModPayloads() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("3");
        registrar.playToServer(C2STerminalPayload.TYPE, C2STerminalPayload.STREAM_CODEC, ServerPayloadHandler::handle);
        registrar.playToClient(S2CTerminalSyncPayload.TYPE, S2CTerminalSyncPayload.STREAM_CODEC, ClientPayloadHandler::handle);
        registrar.playToClient(S2CNetworkOverlayPayload.TYPE, S2CNetworkOverlayPayload.STREAM_CODEC, ClientPayloadHandler::handleOverlay);
        registrar.playToServer(C2SUploadStartPayload.TYPE, C2SUploadStartPayload.STREAM_CODEC, MusicServerHandler::handleStart);
        registrar.playToServer(C2SUploadChunkPayload.TYPE, C2SUploadChunkPayload.STREAM_CODEC, MusicServerHandler::handleChunk);
        registrar.playToServer(C2SUploadFinishPayload.TYPE, C2SUploadFinishPayload.STREAM_CODEC, MusicServerHandler::handleFinish);
        registrar.playToServer(C2SUploadCancelPayload.TYPE, C2SUploadCancelPayload.STREAM_CODEC, MusicServerHandler::handleCancel);
        registrar.playToServer(C2SLibraryQueryPayload.TYPE, C2SLibraryQueryPayload.STREAM_CODEC, MusicServerHandler::handleLibrary);
        registrar.playToServer(C2SDiscCreatePayload.TYPE, C2SDiscCreatePayload.STREAM_CODEC, MusicServerHandler::handleDisc);
        registrar.playToServer(C2STrackDeletePayload.TYPE, C2STrackDeletePayload.STREAM_CODEC, MusicServerHandler::handleDelete);
        registrar.playToServer(C2STrackEditPayload.TYPE, C2STrackEditPayload.STREAM_CODEC, MusicServerHandler::handleEdit);
        registrar.playToClient(S2CUploadProgressPayload.TYPE, S2CUploadProgressPayload.STREAM_CODEC, MusicClientHandler::handleProgress);
        registrar.playToClient(S2CUploadResultPayload.TYPE, S2CUploadResultPayload.STREAM_CODEC, MusicClientHandler::handleResult);
        registrar.playToClient(S2CLibraryPagePayload.TYPE, S2CLibraryPagePayload.STREAM_CODEC, MusicClientHandler::handleLibrary);
        registrar.playToClient(S2CPlaybackStartPayload.TYPE, S2CPlaybackStartPayload.STREAM_CODEC, MusicClientHandler::handlePlaybackStart);
        registrar.playToClient(S2CPlaybackStopPayload.TYPE, S2CPlaybackStopPayload.STREAM_CODEC, MusicClientHandler::handlePlaybackStop);
        registrar.playToClient(S2CPlaybackPausePayload.TYPE, S2CPlaybackPausePayload.STREAM_CODEC, MusicClientHandler::handlePlaybackPause);
        registrar.playToClient(S2CPlaybackResumePayload.TYPE, S2CPlaybackResumePayload.STREAM_CODEC, MusicClientHandler::handlePlaybackResume);
        registrar.playToClient(S2CPlaybackSyncPayload.TYPE, S2CPlaybackSyncPayload.STREAM_CODEC, MusicClientHandler::handlePlaybackSync);
        registrar.playToClient(S2CAudioChunkPayload.TYPE, S2CAudioChunkPayload.STREAM_CODEC, MusicClientHandler::handleAudioChunk);
        registrar.playToClient(S2CBufferStatusPayload.TYPE, S2CBufferStatusPayload.STREAM_CODEC, MusicClientHandler::handleBuffer);
        registrar.playToClient(S2CListenerJoinPayload.TYPE, S2CListenerJoinPayload.STREAM_CODEC, MusicClientHandler::handleJoin);
        registrar.playToClient(S2CListenerLeavePayload.TYPE, S2CListenerLeavePayload.STREAM_CODEC, MusicClientHandler::handleLeave);
    }
}
