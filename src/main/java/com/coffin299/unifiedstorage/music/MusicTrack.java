package com.coffin299.unifiedstorage.music;

import com.google.gson.JsonObject;

import java.util.UUID;

/**
 * 共有ライブラリの1音源メタデータ。
 */
public record MusicTrack(
        UUID id,
        String title,
        String artist,
        String originalFileName,
        String originalFormat,
        float durationSeconds,
        long fileSize,
        UUID uploaderId,
        String uploaderName,
        long uploadedAt,
        String storedFileName,
        String checksum
) {
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("id", this.id.toString());
        json.addProperty("title", this.title);
        json.addProperty("artist", this.artist);
        json.addProperty("originalFileName", this.originalFileName);
        json.addProperty("originalFormat", this.originalFormat);
        json.addProperty("durationSeconds", this.durationSeconds);
        json.addProperty("fileSize", this.fileSize);
        json.addProperty("uploaderId", this.uploaderId.toString());
        json.addProperty("uploaderName", this.uploaderName);
        json.addProperty("uploadedAt", this.uploadedAt);
        json.addProperty("storedFileName", this.storedFileName);
        json.addProperty("checksum", this.checksum);
        return json;
    }

    public static MusicTrack fromJson(JsonObject json) {
        return new MusicTrack(
                UUID.fromString(json.get("id").getAsString()),
                json.get("title").getAsString(),
                json.get("artist").getAsString(),
                json.get("originalFileName").getAsString(),
                json.get("originalFormat").getAsString(),
                json.get("durationSeconds").getAsFloat(),
                json.get("fileSize").getAsLong(),
                UUID.fromString(json.get("uploaderId").getAsString()),
                json.has("uploaderName") ? json.get("uploaderName").getAsString() : "",
                json.get("uploadedAt").getAsLong(),
                json.get("storedFileName").getAsString(),
                json.get("checksum").getAsString()
        );
    }
}
