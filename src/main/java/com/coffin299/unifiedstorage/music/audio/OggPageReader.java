package com.coffin299.unifiedstorage.music.audio;

import java.util.ArrayList;
import java.util.List;

/**
 * Ogg コンテナからパケットを取り出す。
 */
public final class OggPageReader {
    private OggPageReader() {
    }

    public static List<byte[]> packets(byte[] data) {
        List<byte[]> packets = new ArrayList<>();
        int offset = 0;
        byte[] partial = new byte[0];
        while (offset + 27 <= data.length) {
            if (data[offset] != 'O' || data[offset + 1] != 'g' || data[offset + 2] != 'g' || data[offset + 3] != 'S') {
                break;
            }
            int segments = data[offset + 26] & 0xFF;
            int headerSize = 27 + segments;
            if (offset + headerSize > data.length) {
                break;
            }
            int bodySize = 0;
            for (int i = 0; i < segments; i++) {
                bodySize += data[offset + 27 + i] & 0xFF;
            }
            if (offset + headerSize + bodySize > data.length) {
                break;
            }
            int bodyOffset = offset + headerSize;
            int consumed = 0;
            for (int i = 0; i < segments; i++) {
                int lace = data[offset + 27 + i] & 0xFF;
                partial = concat(partial, data, bodyOffset + consumed, lace);
                consumed += lace;
                if (lace < 255) {
                    packets.add(partial);
                    partial = new byte[0];
                }
            }
            offset += headerSize + bodySize;
        }
        return packets;
    }

    private static byte[] concat(byte[] prefix, byte[] source, int start, int length) {
        byte[] out = new byte[prefix.length + length];
        System.arraycopy(prefix, 0, out, 0, prefix.length);
        System.arraycopy(source, start, out, prefix.length, length);
        return out;
    }
}
