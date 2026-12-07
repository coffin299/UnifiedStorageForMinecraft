package com.coffin299.unifiedstorage.music.upload;

import net.minecraft.core.BlockPos;

import java.nio.file.Path;
import java.util.UUID;

/**
 * 進行中アップロードのサーバー状態。
 */
public final class UploadSession {
    public final UUID uploadId;
    public final UUID playerId;
    public final BlockPos pos;
    public final String fileName;
    public final int fileSize;
    public final String checksum;
    public final String title;
    public final String artist;
    public final Path tmpFile;
    public int nextIndex;
    public int receivedBytes;
    public long lastActivityMs;

    public UploadSession(
            UUID uploadId,
            UUID playerId,
            BlockPos pos,
            String fileName,
            int fileSize,
            String checksum,
            String title,
            String artist,
            Path tmpFile
    ) {
        this.uploadId = uploadId;
        this.playerId = playerId;
        this.pos = pos;
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.checksum = checksum;
        this.title = title;
        this.artist = artist;
        this.tmpFile = tmpFile;
        this.lastActivityMs = System.currentTimeMillis();
    }
}
