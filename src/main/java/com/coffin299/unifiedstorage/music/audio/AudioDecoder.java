package com.coffin299.unifiedstorage.music.audio;

import com.coffin299.unifiedstorage.shadow.jcraft.jorbis.Block;
import com.coffin299.unifiedstorage.shadow.jcraft.jorbis.Comment;
import com.coffin299.unifiedstorage.shadow.jcraft.jorbis.DspState;
import com.coffin299.unifiedstorage.shadow.jcraft.jorbis.Info;
import com.coffin299.unifiedstorage.shadow.jcraft.jogg.Packet;
import com.coffin299.unifiedstorage.shadow.jcraft.jogg.Page;
import com.coffin299.unifiedstorage.shadow.jcraft.jogg.StreamState;
import com.coffin299.unifiedstorage.shadow.jcraft.jogg.SyncState;
import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;
import io.github.jaredmdobson.concentus.OpusDecoder;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * MP3 / OGG Vorbis / OPUS を PCM へ展開する。
 */
public final class AudioDecoder {
    private AudioDecoder() {
    }

    public static DecodedAudio decode(byte[] data) throws Exception {
        AudioFormatKind kind = AudioProbe.detect(data);
        return switch (kind) {
            case MP3 -> decodeMp3(data);
            case OGG_VORBIS -> decodeVorbis(data);
            case OGG_OPUS -> decodeOpus(data);
            case UNKNOWN -> throw new IllegalArgumentException("unsupported audio");
        };
    }

    private static DecodedAudio decodeMp3(byte[] data) throws Exception {
        Bitstream bitstream = new Bitstream(new ByteArrayInputStream(data));
        Decoder decoder = new Decoder();
        ByteArrayOutputStream pcm = new ByteArrayOutputStream();
        int sampleRate = 0;
        int channels = 0;
        Header header;
        while ((header = bitstream.readFrame()) != null) {
            SampleBuffer output = (SampleBuffer) decoder.decodeFrame(header, bitstream);
            if (sampleRate == 0) {
                sampleRate = output.getSampleFrequency();
                channels = output.getChannelCount();
                validateFormat(sampleRate, channels);
            }
            short[] buffer = output.getBuffer();
            for (int i = 0; i < output.getBufferLength(); i++) {
                short sample = buffer[i];
                pcm.write(sample & 0xFF);
                pcm.write((sample >> 8) & 0xFF);
            }
            bitstream.closeFrame();
            if (pcm.size() / 2 > AudioLimits.MAX_SAMPLES) {
                throw new IllegalArgumentException("audio too long");
            }
        }
        bitstream.close();
        return new DecodedAudio(sampleRate, channels, toShorts(pcm.toByteArray()));
    }

    private static DecodedAudio decodeVorbis(byte[] data) throws Exception {
        SyncState sync = new SyncState();
        StreamState stream = new StreamState();
        Page page = new Page();
        Packet packet = new Packet();
        Info info = new Info();
        Comment comment = new Comment();
        DspState dsp = new DspState();
        Block block = new Block(dsp);
        sync.init();
        ByteArrayOutputStream pcm = new ByteArrayOutputStream();
        int offset = 0;
        int sampleRate = 0;
        int channels = 0;
        int headerPackets = 0;
        int[] pcmIndex = new int[1];
        while (offset < data.length) {
            int bufferIndex = sync.buffer(data.length - offset);
            byte[] buffer = sync.data;
            int copy = Math.min(4096, data.length - offset);
            System.arraycopy(data, offset, buffer, bufferIndex, copy);
            sync.wrote(copy);
            offset += copy;
            while (sync.pageout(page) == 1) {
                if (headerPackets == 0) {
                    stream.init(page.serialno());
                    info.init();
                    comment.init();
                }
                if (stream.pagein(page) < 0) {
                    continue;
                }
                while (stream.packetout(packet) == 1) {
                    if (headerPackets < 3) {
                        if (info.synthesis_headerin(comment, packet) < 0) {
                            throw new IllegalArgumentException("invalid vorbis header");
                        }
                        headerPackets++;
                        if (headerPackets == 3) {
                            sampleRate = info.rate;
                            channels = info.channels;
                            validateFormat(sampleRate, channels);
                            dsp.synthesis_init(info);
                            block.init(dsp);
                            // JOrbis は index が null だと NPE になる
                            pcmIndex = new int[Math.max(1, channels)];
                        }
                        continue;
                    }
                    if (block.synthesis(packet) == 0) {
                        dsp.synthesis_blockin(block);
                    }
                    float[][][] samples = new float[1][][];
                    int frames;
                    while ((frames = dsp.synthesis_pcmout(samples, pcmIndex)) > 0) {
                        float[][] pcmChannels = samples[0];
                        for (int i = 0; i < frames; i++) {
                            for (int ch = 0; ch < channels; ch++) {
                                // JOrbis は pcmIndex[ch] から有効サンプルが始まる
                                int value = Math.round(pcmChannels[ch][pcmIndex[ch] + i] * 32767.0F);
                                value = Math.max(-32768, Math.min(32767, value));
                                pcm.write(value & 0xFF);
                                pcm.write((value >> 8) & 0xFF);
                            }
                        }
                        dsp.synthesis_read(frames);
                        if (pcm.size() / 2 > AudioLimits.MAX_SAMPLES) {
                            throw new IllegalArgumentException("audio too long");
                        }
                    }
                }
            }
        }
        stream.clear();
        sync.clear();
        return new DecodedAudio(sampleRate, channels, toShorts(pcm.toByteArray()));
    }

    private static DecodedAudio decodeOpus(byte[] data) throws Exception {
        List<byte[]> packets = OggPageReader.packets(data);
        if (packets.size() < 3) {
            throw new IllegalArgumentException("invalid opus");
        }
        byte[] head = packets.get(0);
        if (head.length < 19 || !startsWith(head, "OpusHead")) {
            throw new IllegalArgumentException("missing OpusHead");
        }
        int channels = head[9] & 0xFF;
        int sampleRate = 48000;
        validateFormat(sampleRate, channels);
        OpusDecoder decoder = new OpusDecoder(sampleRate, channels);
        ByteArrayOutputStream pcm = new ByteArrayOutputStream();
        short[] frame = new short[5760 * channels];
        for (int i = 2; i < packets.size(); i++) {
            byte[] packet = packets.get(i);
            int decoded = decoder.decode(packet, 0, packet.length, frame, 0, 5760, false);
            for (int s = 0; s < decoded * channels; s++) {
                short sample = frame[s];
                pcm.write(sample & 0xFF);
                pcm.write((sample >> 8) & 0xFF);
            }
            if (pcm.size() / 2 > AudioLimits.MAX_SAMPLES) {
                throw new IllegalArgumentException("audio too long");
            }
        }
        return new DecodedAudio(sampleRate, channels, toShorts(pcm.toByteArray()));
    }

    private static void validateFormat(int sampleRate, int channels) {
        if (sampleRate <= 0 || sampleRate > AudioLimits.MAX_SAMPLE_RATE) {
            throw new IllegalArgumentException("invalid sample rate");
        }
        if (channels <= 0 || channels > AudioLimits.MAX_CHANNELS) {
            throw new IllegalArgumentException("invalid channels");
        }
    }

    private static boolean startsWith(byte[] data, String token) {
        byte[] needle = token.getBytes(StandardCharsets.US_ASCII);
        if (data.length < needle.length) {
            return false;
        }
        for (int i = 0; i < needle.length; i++) {
            if (data[i] != needle[i]) {
                return false;
            }
        }
        return true;
    }

    private static short[] toShorts(byte[] bytes) {
        short[] samples = new short[bytes.length / 2];
        for (int i = 0; i < samples.length; i++) {
            int lo = bytes[i * 2] & 0xFF;
            int hi = bytes[i * 2 + 1];
            samples[i] = (short) ((hi << 8) | lo);
        }
        return samples;
    }
}
