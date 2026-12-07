package com.coffin299.unifiedstorage.music.packet;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * サーバー受信進捗。
 */
public record S2CUploadProgressPayload(UUID uploadId, int receivedBytes, int totalBytes) implements CustomPacketPayload {
    public static final Type<S2CUploadProgressPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(UnifiedStorage.MOD_ID, "upload_progress")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, S2CUploadProgressPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUUID(payload.uploadId);
                buf.writeVarInt(payload.receivedBytes);
                buf.writeVarInt(payload.totalBytes);
            },
            buf -> new S2CUploadProgressPayload(buf.readUUID(), buf.readVarInt(), buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
