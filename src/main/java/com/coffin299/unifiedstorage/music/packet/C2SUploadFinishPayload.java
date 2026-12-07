package com.coffin299.unifiedstorage.music.packet;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * アップロード完了通知。
 */
public record C2SUploadFinishPayload(UUID uploadId, String checksum) implements CustomPacketPayload {
    public static final Type<C2SUploadFinishPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(UnifiedStorage.MOD_ID, "upload_finish")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, C2SUploadFinishPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUUID(payload.uploadId);
                buf.writeUtf(payload.checksum, 64);
            },
            buf -> new C2SUploadFinishPayload(buf.readUUID(), buf.readUtf(64))
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
