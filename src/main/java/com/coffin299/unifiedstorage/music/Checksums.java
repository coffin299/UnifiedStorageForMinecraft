package com.coffin299.unifiedstorage.music;

import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * アップロード検証用 SHA-256。
 */
public final class Checksums {
    private Checksums() {
    }

    public static String sha256(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(data));
        } catch (Exception exception) {
            throw new IllegalStateException("sha256 unavailable", exception);
        }
    }
}
