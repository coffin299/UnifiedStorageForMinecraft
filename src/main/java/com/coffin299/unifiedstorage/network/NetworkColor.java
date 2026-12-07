package com.coffin299.unifiedstorage.network;

import java.util.UUID;

/**
 * ネットワーク UUID から安定した識別色を作る。
 */
public final class NetworkColor {
    private NetworkColor() {
    }

    /**
     * UUID を色相に写し、彩度と明度は固定する。
     */
    public static int fromUuid(UUID id) {
        // 上位ビットから色相を決める
        int hash = id.hashCode();
        float hue = (hash & 0xFFFF) / 65535.0F;
        return hsvToRgb(hue, 0.72F, 1.0F);
    }

    public static float red(int rgb) {
        return ((rgb >> 16) & 0xFF) / 255.0F;
    }

    public static float green(int rgb) {
        return ((rgb >> 8) & 0xFF) / 255.0F;
    }

    public static float blue(int rgb) {
        return (rgb & 0xFF) / 255.0F;
    }

    public static String formatHex(int color) {
        // 表示用に # 付きの6桁へ揃える
        return String.format("#%06X", color & 0xFFFFFF);
    }

    public static Integer parseHex(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String text = raw.trim();
        if (text.startsWith("#")) {
            // # はあってもなくても読む
            text = text.substring(1);
        }
        if (text.length() == 3) {
            // #RGB は各桁を重ねて6桁にする
            text = "" + text.charAt(0) + text.charAt(0) + text.charAt(1) + text.charAt(1) + text.charAt(2) + text.charAt(2);
        }
        if (text.length() != 6) {
            return null;
        }
        try {
            return Integer.parseInt(text, 16) & 0xFFFFFF;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static int hsvToRgb(float hue, float saturation, float value) {
        float h = (hue - (float) Math.floor(hue)) * 6.0F;
        int sector = (int) h;
        float f = h - sector;
        float p = value * (1.0F - saturation);
        float q = value * (1.0F - saturation * f);
        float t = value * (1.0F - saturation * (1.0F - f));
        float r;
        float g;
        float b;
        switch (sector) {
            case 0 -> {
                r = value;
                g = t;
                b = p;
            }
            case 1 -> {
                r = q;
                g = value;
                b = p;
            }
            case 2 -> {
                r = p;
                g = value;
                b = t;
            }
            case 3 -> {
                r = p;
                g = q;
                b = value;
            }
            case 4 -> {
                r = t;
                g = p;
                b = value;
            }
            default -> {
                r = value;
                g = p;
                b = q;
            }
        }
        int ri = Math.round(r * 255.0F);
        int gi = Math.round(g * 255.0F);
        int bi = Math.round(b * 255.0F);
        return (ri << 16) | (gi << 8) | bi;
    }
}
