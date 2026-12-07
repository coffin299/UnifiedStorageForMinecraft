package com.coffin299.unifiedstorage.music.upload;

import com.coffin299.unifiedstorage.UnifiedStorage;
import com.coffin299.unifiedstorage.item.NetworkMusicDiscData;
import com.coffin299.unifiedstorage.item.NetworkMusicDiscItem;
import com.coffin299.unifiedstorage.music.Checksums;
import com.coffin299.unifiedstorage.music.MusicAccess;
import com.coffin299.unifiedstorage.music.MusicConfig;
import com.coffin299.unifiedstorage.music.MusicLibrary;
import com.coffin299.unifiedstorage.music.MusicPaths;
import com.coffin299.unifiedstorage.music.MusicTrack;
import com.coffin299.unifiedstorage.music.audio.AudioDecoder;
import com.coffin299.unifiedstorage.music.audio.AudioFormatKind;
import com.coffin299.unifiedstorage.music.audio.AudioProbe;
import com.coffin299.unifiedstorage.music.audio.DecodedAudio;
import com.coffin299.unifiedstorage.music.audio.FfmpegSupport;
import com.coffin299.unifiedstorage.music.packet.C2SUploadChunkPayload;
import com.coffin299.unifiedstorage.music.packet.C2SUploadFinishPayload;
import com.coffin299.unifiedstorage.music.packet.C2SUploadStartPayload;
import com.coffin299.unifiedstorage.music.packet.S2CUploadProgressPayload;
import com.coffin299.unifiedstorage.music.packet.S2CUploadResultPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * チャンク分割アップロードの受信・検証・登録。
 */
public final class UploadManager {
    private static final long TIMEOUT_MS = 60_000L;
    private static final Map<UUID, UploadSession> SESSIONS = new ConcurrentHashMap<>();

    private UploadManager() {
    }

    public static void start(ServerPlayer player, C2SUploadStartPayload payload) {
        if (!MusicAccess.canUseOpenMenu(player, payload.pos())) {
            fail(player, payload.uploadId(), "denied");
            return;
        }
        if (!MusicAccess.canUpload(player)) {
            player.displayClientMessage(Component.translatable("message.unifiedstorage.music.admin_only"), true);
            fail(player, payload.uploadId(), "admin_only");
            return;
        }
        if (payload.fileSize() <= 0 || payload.fileSize() > MusicConfig.MAX_UPLOAD_BYTES.get()) {
            fail(player, payload.uploadId(), "size");
            return;
        }
        if (SESSIONS.size() >= MusicConfig.MAX_CONCURRENT_UPLOADS.get()) {
            fail(player, payload.uploadId(), "busy");
            return;
        }
        if (SESSIONS.containsKey(payload.uploadId()) || hasPlayerUpload(player.getUUID())) {
            fail(player, payload.uploadId(), "duplicate_session");
            return;
        }
        try {
            MusicPaths.ensureDirectories();
            var tmp = MusicPaths.tmpFile(payload.uploadId());
            Files.deleteIfExists(tmp);
            Files.write(tmp, new byte[0]);
            SESSIONS.put(payload.uploadId(), new UploadSession(
                    payload.uploadId(),
                    player.getUUID(),
                    payload.pos(),
                    payload.fileName(),
                    payload.fileSize(),
                    payload.checksum(),
                    sanitize(payload.title()),
                    sanitize(payload.artist()),
                    tmp
            ));
        } catch (IOException exception) {
            fail(player, payload.uploadId(), "io");
        }
    }

    public static void chunk(ServerPlayer player, C2SUploadChunkPayload payload) {
        UploadSession session = SESSIONS.get(payload.uploadId());
        if (session == null || !session.playerId.equals(player.getUUID())) {
            return;
        }
        if (!MusicAccess.canUseOpenMenu(player, session.pos)) {
            cancel(player, payload.uploadId());
            return;
        }
        if (payload.data().length == 0 || payload.data().length > C2SUploadChunkPayload.MAX_CHUNK_BYTES) {
            cancel(player, payload.uploadId());
            fail(player, payload.uploadId(), "chunk");
            return;
        }
        if (payload.index() != session.nextIndex) {
            cancel(player, payload.uploadId());
            fail(player, payload.uploadId(), "order");
            return;
        }
        if (session.receivedBytes + payload.data().length > session.fileSize) {
            cancel(player, payload.uploadId());
            fail(player, payload.uploadId(), "overflow");
            return;
        }
        try {
            Files.write(session.tmpFile, payload.data(), StandardOpenOption.APPEND);
            session.nextIndex++;
            session.receivedBytes += payload.data().length;
            session.lastActivityMs = System.currentTimeMillis();
            PacketDistributor.sendToPlayer(player, new S2CUploadProgressPayload(session.uploadId, session.receivedBytes, session.fileSize));
        } catch (IOException exception) {
            cancel(player, payload.uploadId());
            fail(player, payload.uploadId(), "io");
        }
    }

    public static void finish(ServerPlayer player, C2SUploadFinishPayload payload) {
        UploadSession session = SESSIONS.remove(payload.uploadId());
        if (session == null || !session.playerId.equals(player.getUUID())) {
            return;
        }
        try {
            byte[] data = Files.readAllBytes(session.tmpFile);
            Files.deleteIfExists(session.tmpFile);
            if (data.length != session.fileSize || session.receivedBytes != session.fileSize) {
                fail(player, session.uploadId, "incomplete");
                return;
            }
            String actual = Checksums.sha256(data);
            if (!actual.equalsIgnoreCase(session.checksum) || !actual.equalsIgnoreCase(payload.checksum())) {
                fail(player, session.uploadId, "checksum");
                return;
            }
            AudioFormatKind kind = AudioProbe.detect(data);
            if (kind == AudioFormatKind.UNKNOWN) {
                fail(player, session.uploadId, "format");
                return;
            }
            DecodedAudio decoded = AudioDecoder.decode(data);
            if (decoded.durationSeconds() <= 0.05F) {
                fail(player, session.uploadId, "decode");
                return;
            }
            MusicLibrary library = MusicLibrary.get();
            Optional<MusicTrack> duplicate = library.findByChecksum(actual);
            MusicTrack track;
            if (duplicate.isPresent()) {
                track = duplicate.get();
            } else {
                if (!library.canAcceptNewTrack(data.length)) {
                    fail(player, session.uploadId, "library_full");
                    return;
                }
                track = storeNewTrack(player, session, data, kind, decoded, actual);
            }
            boolean discCreated = giveDisc(player, track);
            PacketDistributor.sendToPlayer(player, new S2CUploadResultPayload(
                    session.uploadId,
                    true,
                    discCreated,
                    duplicate.isPresent() ? "duplicate" : "ok",
                    track.title(),
                    track.artist(),
                    track.durationSeconds()
            ));
        } catch (Throwable throwable) {
            // NoClassDefFoundError など Exception 以外もアップロード失敗として返す
            UnifiedStorage.LOGGER.warn("Upload finish failed", throwable);
            fail(player, session.uploadId, "invalid_audio");
        }
    }

    public static void cancel(ServerPlayer player, UUID uploadId) {
        UploadSession session = SESSIONS.remove(uploadId);
        if (session == null) {
            return;
        }
        if (player != null && !session.playerId.equals(player.getUUID())) {
            SESSIONS.put(uploadId, session);
            return;
        }
        deleteQuietly(session);
    }

    public static void cancelPlayer(UUID playerId) {
        Iterator<UploadSession> iterator = SESSIONS.values().iterator();
        while (iterator.hasNext()) {
            UploadSession session = iterator.next();
            if (session.playerId.equals(playerId)) {
                iterator.remove();
                deleteQuietly(session);
            }
        }
    }

    public static void tick() {
        long now = System.currentTimeMillis();
        Iterator<UploadSession> iterator = SESSIONS.values().iterator();
        while (iterator.hasNext()) {
            UploadSession session = iterator.next();
            if (now - session.lastActivityMs > TIMEOUT_MS) {
                iterator.remove();
                deleteQuietly(session);
            }
        }
    }

    public static boolean giveDisc(ServerPlayer player, MusicTrack track) {
        ItemStack disc = NetworkMusicDiscItem.create(new NetworkMusicDiscData(
                track.id(),
                track.title(),
                track.artist(),
                track.durationSeconds()
        ));
        if (!player.getInventory().add(disc)) {
            player.drop(disc, false);
            player.displayClientMessage(Component.translatable("message.unifiedstorage.music.inventory_full"), true);
        }
        return true;
    }

    private static MusicTrack storeNewTrack(
            ServerPlayer player,
            UploadSession session,
            byte[] data,
            AudioFormatKind kind,
            DecodedAudio decoded,
            String checksum
    ) throws Exception {
        UUID id = UUID.randomUUID();
        String ext = AudioProbe.extensionOf(kind);
        var original = MusicPaths.trackFile(id, ext);
        Files.write(original, data);
        var stored = original;
        String storedName = original.getFileName().toString();
        long storedSize = data.length;
        if (FfmpegSupport.available()) {
            var converted = MusicPaths.trackFile(id, "ogg");
            if (FfmpegSupport.convertToOgg(original, converted)) {
                try {
                    // 変換後も Java でデコードできる場合だけ差し替える
                    AudioDecoder.decode(Files.readAllBytes(converted));
                    if (!converted.equals(original)) {
                        Files.deleteIfExists(original);
                    }
                    stored = converted;
                    storedName = converted.getFileName().toString();
                    storedSize = Files.size(converted);
                } catch (Exception ignored) {
                    if (!converted.equals(original)) {
                        Files.deleteIfExists(converted);
                    }
                }
            }
        }
        MusicTrack track = new MusicTrack(
                id,
                session.title.isBlank() ? session.fileName : session.title,
                session.artist,
                session.fileName,
                kind.name(),
                decoded.durationSeconds(),
                storedSize,
                player.getUUID(),
                player.getGameProfile().getName(),
                System.currentTimeMillis(),
                storedName,
                checksum
        );
        MusicLibrary.get().add(track);
        return track;
    }

    private static boolean hasPlayerUpload(UUID playerId) {
        for (UploadSession session : SESSIONS.values()) {
            if (session.playerId.equals(playerId)) {
                return true;
            }
        }
        return false;
    }

    private static void fail(ServerPlayer player, UUID uploadId, String message) {
        PacketDistributor.sendToPlayer(player, new S2CUploadResultPayload(uploadId, false, false, message, "", "", 0.0F));
    }

    private static void deleteQuietly(UploadSession session) {
        try {
            Files.deleteIfExists(session.tmpFile);
        } catch (IOException ignored) {
        }
    }

    private static String sanitize(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        return trimmed.length() > 64 ? trimmed.substring(0, 64) : trimmed;
    }
}
