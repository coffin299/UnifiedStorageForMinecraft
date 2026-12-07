package com.coffin299.unifiedstorage.music.audio;

/**
 * 再生用に展開した PCM。samples は interleaved 16bit。
 */
public record DecodedAudio(int sampleRate, int channels, short[] samples) {
    public float durationSeconds() {
        if (this.sampleRate <= 0 || this.channels <= 0) {
            return 0.0F;
        }
        return (this.samples.length / (float) this.channels) / this.sampleRate;
    }
}
