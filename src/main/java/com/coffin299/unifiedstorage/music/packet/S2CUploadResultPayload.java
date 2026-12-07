package com.coffin299.unifiedstorage.music.packet;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * アップロード結果とレコード生成結果。
 */
public record S2CUploadResultPayload(
        UUID uploadId,
        boolean success,
        boolean discCreated,
        String message,
        String title,
        String artist,
        float durationSeconds
) implements CustomPacketPayload {
    public static final Type<S2CUploadResultPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(UnifiedStorage.MOD_ID, "upload_result")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, S2CUploadResultPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUUID(payload.uploadId);
                buf.writeBoolean(payload.success);
                buf.writeBoolean(payload.discCreated);
                buf.writeUtf(payload.message, 128);
                buf.writeUtf(payload.title, 64);
                buf.writeUtf(payload.artist, 64);
                buf.writeFloat(payload.durationSeconds);
            },
            buf -> new S2CUploadResultPayload(
                    buf.readUUID(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readUtf(128),
                    buf.readUtf(64),
                    buf.readUtf(64),
                    buf.readFloat()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
