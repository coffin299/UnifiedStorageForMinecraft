package com.coffin299.unifiedstorage.music.packet;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * 再生用 PCM チャンク。clientbound 上限内に収める。
 */
public record S2CAudioChunkPayload(
        UUID sessionId,
        int sequence,
        int sampleIndex,
        byte[] pcm
) implements CustomPacketPayload {
    public static final int MAX_PCM_BYTES = 16 * 1024;
    public static final Type<S2CAudioChunkPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(UnifiedStorage.MOD_ID, "audio_chunk")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, S2CAudioChunkPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUUID(payload.sessionId);
                buf.writeVarInt(payload.sequence);
                buf.writeVarInt(payload.sampleIndex);
                buf.writeByteArray(payload.pcm);
            },
            buf -> new S2CAudioChunkPayload(buf.readUUID(), buf.readVarInt(), buf.readVarInt(), buf.readByteArray(MAX_PCM_BYTES))
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
