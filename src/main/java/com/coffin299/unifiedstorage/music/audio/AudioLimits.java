package com.coffin299.unifiedstorage.music.audio;

/**
 * 不正音声によるメモリ・CPU 消費を抑える上限。
 */
public final class AudioLimits {
    public static final int MAX_SAMPLE_RATE = 48000;
    public static final int MAX_CHANNELS = 2;
    public static final int MAX_DURATION_SECONDS = 600;
    public static final int MAX_SAMPLES = MAX_SAMPLE_RATE * MAX_CHANNELS * MAX_DURATION_SECONDS;

    private AudioLimits() {
    }
}
