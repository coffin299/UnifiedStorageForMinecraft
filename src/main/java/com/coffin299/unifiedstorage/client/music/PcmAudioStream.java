package com.coffin299.unifiedstorage.client.music;

import net.minecraft.client.sounds.AudioStream;

import javax.sound.sampled.AudioFormat;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * サーバーから届いた PCM を OpenAL ストリームとして読む。
 */
public final class PcmAudioStream implements AudioStream {
    private final AudioFormat format;
    private final ConcurrentLinkedQueue<byte[]> queue = new ConcurrentLinkedQueue<>();
    private byte[] current = new byte[0];
    private int offset;
    private volatile boolean closed;
    private volatile boolean paused;
    private int bufferedBytes;

    public PcmAudioStream(int sampleRate, int channels) {
        this.format = new AudioFormat(sampleRate, 16, channels, true, false);
    }

    public void push(byte[] pcm) {
        if (!this.closed && pcm.length > 0) {
            this.queue.add(pcm);
            this.bufferedBytes += pcm.length;
        }
    }

    public void pause(boolean value) {
        this.paused = value;
    }

    public int bufferedBytes() {
        return this.bufferedBytes;
    }

    @Override
    public AudioFormat getFormat() {
        return this.format;
    }

    @Override
    public ByteBuffer read(int capacity) {
        if (this.closed) {
            return null;
        }
        ByteBuffer buffer = ByteBuffer.allocateDirect(capacity).order(ByteOrder.LITTLE_ENDIAN);
        while (buffer.remaining() > 0) {
            if (this.paused) {
                break;
            }
            if (this.offset >= this.current.length) {
                byte[] next = this.queue.poll();
                if (next == null) {
                    break;
                }
                this.current = next;
                this.offset = 0;
                this.bufferedBytes = Math.max(0, this.bufferedBytes - next.length);
            }
            int copy = Math.min(buffer.remaining(), this.current.length - this.offset);
            buffer.put(this.current, this.offset, copy);
            this.offset += copy;
        }
        // PCM 未到着時は要求サイズ分の無音を返し、OpenAL キューが空になって停止しないようにする
        if (buffer.position() == 0 && !this.closed) {
            int frameBytes = Math.max(2, this.format.getFrameSize());
            int silence = capacity - (capacity % frameBytes);
            if (silence <= 0) {
                silence = Math.min(capacity, frameBytes);
            }
            for (int i = 0; i < silence; i++) {
                buffer.put((byte) 0);
            }
        }
        buffer.flip();
        return buffer;
    }

    @Override
    public void close() {
        this.closed = true;
        this.queue.clear();
    }
}
