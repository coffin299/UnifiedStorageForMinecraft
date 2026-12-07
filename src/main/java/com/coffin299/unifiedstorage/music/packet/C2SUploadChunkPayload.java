package com.coffin299.unifiedstorage.music.packet;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * アップロード分割チャンク。1パケット 24KiB 未満。
 */
public record C2SUploadChunkPayload(UUID uploadId, int index, byte[] data) implements CustomPacketPayload {
    public static final int MAX_CHUNK_BYTES = 24 * 1024;
    public static final Type<C2SUploadChunkPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(UnifiedStorage.MOD_ID, "upload_chunk")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, C2SUploadChunkPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUUID(payload.uploadId);
                buf.writeVarInt(payload.index);
                buf.writeByteArray(payload.data);
            },
            buf -> new C2SUploadChunkPayload(buf.readUUID(), buf.readVarInt(), buf.readByteArray(MAX_CHUNK_BYTES))
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
