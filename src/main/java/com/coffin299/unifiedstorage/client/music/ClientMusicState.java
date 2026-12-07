package com.coffin299.unifiedstorage.client.music;

import com.coffin299.unifiedstorage.music.packet.MusicTrackSummary;
import com.coffin299.unifiedstorage.music.packet.S2CLibraryPagePayload;
import com.coffin299.unifiedstorage.music.packet.S2CUploadProgressPayload;
import com.coffin299.unifiedstorage.music.packet.S2CUploadResultPayload;

import java.util.List;
import java.util.UUID;

/**
 * 音楽 GUI のクライアント状態。
 */
public final class ClientMusicState {
    private static List<MusicTrackSummary> tracks = List.of();
    private static int page;
    private static int pageCount = 1;
    private static boolean admin;
    private static boolean ffmpegAvailable = true;
    private static UUID uploadId;
    private static int receivedBytes;
    private static int totalBytes;
    private static S2CUploadResultPayload lastResult;
    private static int tab;
    // サーバー側の変換・登録待ち
    private static boolean converting;

    private ClientMusicState() {
    }

    public static void acceptLibrary(S2CLibraryPagePayload payload) {
        tracks = List.copyOf(payload.tracks());
        page = payload.page();
        pageCount = payload.pageCount();
        admin = payload.admin();
        ffmpegAvailable = payload.ffmpegAvailable();
    }

    public static void acceptProgress(S2CUploadProgressPayload payload) {
        uploadId = payload.uploadId();
        receivedBytes = payload.receivedBytes();
        totalBytes = payload.totalBytes();
    }

    public static void acceptResult(S2CUploadResultPayload payload) {
        lastResult = payload;
        tab = 2;
        uploadId = payload.uploadId();
        converting = false;
    }

    public static List<MusicTrackSummary> tracks() {
        return tracks;
    }

    public static int page() {
        return page;
    }

    public static int pageCount() {
        return pageCount;
    }

    public static boolean admin() {
        return admin;
    }

    public static boolean ffmpegAvailable() {
        return ffmpegAvailable;
    }

    public static int progressPercent() {
        if (totalBytes <= 0) {
            return 0;
        }
        return Math.min(100, (receivedBytes * 100) / totalBytes);
    }

    public static S2CUploadResultPayload lastResult() {
        return lastResult;
    }

    public static void clearResult() {
        lastResult = null;
    }

    public static int tab() {
        return tab;
    }

    public static void setTab(int value) {
        tab = value;
    }

    public static void setConverting(boolean value) {
        converting = value;
    }

    public static boolean converting() {
        return converting;
    }
}
