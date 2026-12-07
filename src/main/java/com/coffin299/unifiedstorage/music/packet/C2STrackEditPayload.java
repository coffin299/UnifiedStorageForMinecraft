package com.coffin299.unifiedstorage.music.packet;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * 共有音源の表示名と元ファイル名を更新する。
 */
public record C2STrackEditPayload(
        BlockPos pos,
        UUID trackId,
        String title,
        String artist,
        String originalFileName,
        String titleQuery,
        String artistQuery,
        int page
) implements CustomPacketPayload {
    public static final Type<C2STrackEditPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(UnifiedStorage.MOD_ID, "track_edit")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, C2STrackEditPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBlockPos(payload.pos);
                buf.writeUUID(payload.trackId);
                buf.writeUtf(payload.title, 64);
                buf.writeUtf(payload.artist, 64);
                buf.writeUtf(payload.originalFileName, 128);
                buf.writeUtf(payload.titleQuery, 64);
                buf.writeUtf(payload.artistQuery, 64);
                buf.writeVarInt(payload.page);
            },
            buf -> new C2STrackEditPayload(
                    buf.readBlockPos(),
                    buf.readUUID(),
                    buf.readUtf(64),
                    buf.readUtf(64),
                    buf.readUtf(128),
                    buf.readUtf(64),
                    buf.readUtf(64),
                    buf.readVarInt()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
