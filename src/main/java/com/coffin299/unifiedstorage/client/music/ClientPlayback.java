package com.coffin299.unifiedstorage.client.music;

import com.coffin299.unifiedstorage.music.packet.S2CAudioChunkPayload;
import com.coffin299.unifiedstorage.music.packet.S2CBufferStatusPayload;
import com.coffin299.unifiedstorage.music.packet.S2CListenerJoinPayload;
import com.coffin299.unifiedstorage.music.packet.S2CListenerLeavePayload;
import com.coffin299.unifiedstorage.UnifiedStorage;
import com.coffin299.unifiedstorage.music.packet.S2CPlaybackStartPayload;
import net.minecraft.client.Minecraft;

import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * クライアント側の再生セッションと順序制御。
 */
public final class ClientPlayback {
    private static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<>();

    private ClientPlayback() {
    }

    public static void start(S2CPlaybackStartPayload payload) {
        stop(payload.sessionId());
        PcmAudioStream stream = new PcmAudioStream(payload.sampleRate(), payload.channels());
        MusicSoundInstance instance = new MusicSoundInstance(payload.jukeboxPos(), payload.entityId(), payload.range(), stream);
        Session session = new Session(stream, instance);
        SESSIONS.put(payload.sessionId(), session);
        Minecraft.getInstance().getSoundManager().play(instance);
        UnifiedStorage.LOGGER.info("Client started network disc sound at {}", payload.jukeboxPos());
    }

    public static void stop(UUID sessionId) {
        Session session = SESSIONS.remove(sessionId);
        if (session == null) {
            return;
        }
        session.stream.close();
        Minecraft.getInstance().getSoundManager().stop(session.instance);
    }

    public static void pause(UUID sessionId) {
        Session session = SESSIONS.get(sessionId);
        if (session != null) {
            session.stream.pause(true);
        }
    }

    public static void resume(UUID sessionId, int sampleIndex) {
        Session session = SESSIONS.get(sessionId);
        if (session != null) {
            session.stream.pause(false);
        }
    }

    public static void sync(UUID sessionId, int sampleIndex) {
        // 再生位置の同期通知。クライアントは受信済みバッファを優先する
    }

    public static void acceptChunk(S2CAudioChunkPayload payload) {
        Session session = SESSIONS.get(payload.sessionId());
        if (session == null) {
            return;
        }
        // 途中参加ではサーバー側 sequence が 0 以外から始まる
        if (!session.started && session.pending.isEmpty()) {
            session.nextSequence = payload.sequence();
            session.started = true;
        }
        session.pending.put(payload.sequence(), payload.pcm());
        while (session.pending.containsKey(session.nextSequence)) {
            session.stream.push(session.pending.remove(session.nextSequence));
            session.nextSequence++;
        }
    }

    public static void bufferStatus(S2CBufferStatusPayload payload) {
        // バッファ状態はクライアント側で保持する
    }

    public static void listenerJoin(S2CListenerJoinPayload payload) {
        // 参加通知。再生開始は PlaybackStart で行う
    }

    public static void listenerLeave(S2CListenerLeavePayload payload) {
        stop(payload.sessionId());
    }

    private static final class Session {
        private final PcmAudioStream stream;
        private final MusicSoundInstance instance;
        private final TreeMap<Integer, byte[]> pending = new TreeMap<>();
        private int nextSequence;
        private boolean started;

        private Session(PcmAudioStream stream, MusicSoundInstance instance) {
            this.stream = stream;
            this.instance = instance;
        }
    }
}
