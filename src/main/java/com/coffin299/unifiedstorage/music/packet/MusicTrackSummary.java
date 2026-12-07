package com.coffin299.unifiedstorage.music.packet;

import com.coffin299.unifiedstorage.music.MusicTrack;
import net.minecraft.network.RegistryFriendlyByteBuf;

import java.util.UUID;

/**
 * GUI 一覧用の音源要約。
 */
public record MusicTrackSummary(
        UUID id,
        String title,
        String artist,
        String originalFileName,
        String uploaderName,
        float durationSeconds,
        String format,
        long fileSize
) {
    public static MusicTrackSummary from(MusicTrack track) {
        return new MusicTrackSummary(
                track.id(),
                track.title(),
                track.artist(),
                track.originalFileName(),
                track.uploaderName(),
                track.durationSeconds(),
                track.originalFormat(),
                track.fileSize()
        );
    }

    public static void write(RegistryFriendlyByteBuf buf, MusicTrackSummary summary) {
        buf.writeUUID(summary.id);
        buf.writeUtf(summary.title);
        buf.writeUtf(summary.artist);
        buf.writeUtf(summary.originalFileName);
        buf.writeUtf(summary.uploaderName);
        buf.writeFloat(summary.durationSeconds);
        buf.writeUtf(summary.format);
        buf.writeVarLong(summary.fileSize);
    }

    public static MusicTrackSummary read(RegistryFriendlyByteBuf buf) {
        return new MusicTrackSummary(
                buf.readUUID(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readFloat(),
                buf.readUtf(),
                buf.readVarLong()
        );
    }
}
