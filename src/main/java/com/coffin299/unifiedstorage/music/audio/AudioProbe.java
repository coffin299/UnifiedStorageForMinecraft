package com.coffin299.unifiedstorage.music.audio;

import java.nio.charset.StandardCharsets;

/**
 * 拡張子ではなくマジックバイトで形式を判定する。
 */
public final class AudioProbe {
    private AudioProbe() {
    }

    public static AudioFormatKind detect(byte[] data) {
        if (data == null || data.length < 4) {
            return AudioFormatKind.UNKNOWN;
        }
        if (isMp3(data)) {
            return AudioFormatKind.MP3;
        }
        if (isOgg(data)) {
            if (containsAscii(data, "OpusHead")) {
                return AudioFormatKind.OGG_OPUS;
            }
            if (containsAscii(data, "vorbis")) {
                return AudioFormatKind.OGG_VORBIS;
            }
        }
        return AudioFormatKind.UNKNOWN;
    }

    public static String extensionOf(AudioFormatKind kind) {
        return switch (kind) {
            case MP3 -> "mp3";
            case OGG_VORBIS -> "ogg";
            case OGG_OPUS -> "opus";
            case UNKNOWN -> "bin";
        };
    }

    private static boolean isMp3(byte[] data) {
        if (data.length >= 3 && data[0] == 'I' && data[1] == 'D' && data[2] == '3') {
            return true;
        }
        int b0 = data[0] & 0xFF;
        int b1 = data[1] & 0xFF;
        return b0 == 0xFF && (b1 & 0xE0) == 0xE0;
    }

    private static boolean isOgg(byte[] data) {
        return data[0] == 'O' && data[1] == 'g' && data[2] == 'g' && data[3] == 'S';
    }

    private static boolean containsAscii(byte[] data, String token) {
        byte[] needle = token.getBytes(StandardCharsets.US_ASCII);
        int limit = Math.min(data.length - needle.length, 4096);
        for (int i = 0; i <= limit; i++) {
            boolean match = true;
            for (int j = 0; j < needle.length; j++) {
                if (data[i + j] != needle[j]) {
                    match = false;
                    break;
                }
            }
            if (match) {
                return true;
            }
        }
        return false;
    }
}
