package com.coffin299.unifiedstorage.music;

import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * サーバー専用の音楽保存パス。ファイル名は UUID のみを使う。
 */
public final class MusicPaths {
    private MusicPaths() {
    }

    public static Path root() {
        return FMLPaths.CONFIGDIR.get().resolve("unifiedstorage").resolve("music");
    }

    public static Path libraryFile() {
        return root().resolve("library.json");
    }

    public static Path tracksDir() {
        return root().resolve("tracks");
    }

    public static Path tmpDir() {
        return root().resolve("tmp");
    }

    /**
     * UUID 以外のパス要素を拒否する。
     */
    public static Path trackFile(UUID id, String extension) {
        String safeExt = sanitizeExtension(extension);
        Path file = tracksDir().resolve(id + "." + safeExt).normalize();
        if (!file.startsWith(tracksDir().normalize())) {
            throw new IllegalArgumentException("invalid track path");
        }
        return file;
    }

    public static Path tmpFile(UUID uploadId) {
        Path file = tmpDir().resolve(uploadId + ".part").normalize();
        if (!file.startsWith(tmpDir().normalize())) {
            throw new IllegalArgumentException("invalid tmp path");
        }
        return file;
    }

    public static void ensureDirectories() throws IOException {
        Files.createDirectories(tracksDir());
        Files.createDirectories(tmpDir());
    }

    private static String sanitizeExtension(String extension) {
        if (extension == null) {
            return "bin";
        }
        String lower = extension.toLowerCase();
        if (lower.equals("mp3") || lower.equals("ogg") || lower.equals("opus")) {
            return lower;
        }
        return "bin";
    }
}
