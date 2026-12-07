package com.coffin299.unifiedstorage.music.audio;

import com.coffin299.unifiedstorage.UnifiedStorage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/**
 * PATH 上の FFmpeg があれば再生用 OGG へ変換する。
 */
public final class FfmpegSupport {
    private static Boolean available;

    private FfmpegSupport() {
    }

    public static synchronized boolean available() {
        if (available == null) {
            available = detect();
            if (!available) {
                UnifiedStorage.LOGGER.warn("FFmpeg was not found. Music uploads will keep original audio and decode with Java.");
            } else {
                UnifiedStorage.LOGGER.info("FFmpeg detected. Music uploads will be converted to OGG Vorbis.");
            }
        }
        return available;
    }

    public static boolean convertToOgg(Path input, Path output) {
        if (!available()) {
            return false;
        }
        Process process = null;
        try {
            process = new ProcessBuilder(
                    "ffmpeg",
                    "-y",
                    "-i", input.toAbsolutePath().toString(),
                    "-vn",
                    "-ac", "2",
                    "-ar", "44100",
                    "-c:a", "libvorbis",
                    output.toAbsolutePath().toString()
            ).redirectErrorStream(true).start();
            Process running = process;
            // 出力を読まないとパイプが詰まって waitFor が終わらない
            Thread drain = new Thread(() -> {
                try (var in = running.getInputStream()) {
                    in.transferTo(java.io.OutputStream.nullOutputStream());
                } catch (IOException ignored) {
                }
            }, "unifiedstorage-ffmpeg-drain");
            drain.setDaemon(true);
            drain.start();
            boolean finished = process.waitFor(120, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return false;
            }
            drain.join(1000L);
            return process.exitValue() == 0 && Files.isRegularFile(output) && Files.size(output) > 0;
        } catch (Exception exception) {
            UnifiedStorage.LOGGER.warn("FFmpeg conversion failed", exception);
            return false;
        } finally {
            if (process != null) {
                process.destroy();
            }
        }
    }

    private static boolean detect() {
        Process process = null;
        try {
            process = new ProcessBuilder("ffmpeg", "-version").redirectErrorStream(true).start();
            boolean finished = process.waitFor(5, TimeUnit.SECONDS);
            return finished && process.exitValue() == 0;
        } catch (IOException | InterruptedException exception) {
            return false;
        } finally {
            if (process != null) {
                process.destroy();
            }
        }
    }
}
