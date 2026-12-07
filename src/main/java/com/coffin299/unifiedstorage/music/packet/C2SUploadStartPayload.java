package com.coffin299.unifiedstorage.music.packet;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * アップロード開始。
 */
public record C2SUploadStartPayload(
        UUID uploadId,
        BlockPos pos,
        String fileName,
        int fileSize,
        String checksum,
        String title,
        String artist
) implements CustomPacketPayload {
    public static final Type<C2SUploadStartPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(UnifiedStorage.MOD_ID, "upload_start")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, C2SUploadStartPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUUID(payload.uploadId);
                buf.writeBlockPos(payload.pos);
                buf.writeUtf(payload.fileName, 128);
                buf.writeVarInt(payload.fileSize);
                buf.writeUtf(payload.checksum, 64);
                buf.writeUtf(payload.title, 64);
                buf.writeUtf(payload.artist, 64);
            },
            buf -> new C2SUploadStartPayload(
                    buf.readUUID(),
                    buf.readBlockPos(),
                    buf.readUtf(128),
                    buf.readVarInt(),
                    buf.readUtf(64),
                    buf.readUtf(64),
                    buf.readUtf(64)
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
