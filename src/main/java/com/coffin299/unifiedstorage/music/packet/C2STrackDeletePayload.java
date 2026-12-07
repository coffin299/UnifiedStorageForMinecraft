package com.coffin299.unifiedstorage.music.packet;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * 管理者による共有音源削除。
 */
public record C2STrackDeletePayload(BlockPos pos, UUID trackId) implements CustomPacketPayload {
    public static final Type<C2STrackDeletePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(UnifiedStorage.MOD_ID, "track_delete")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, C2STrackDeletePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBlockPos(payload.pos);
                buf.writeUUID(payload.trackId);
            },
            buf -> new C2STrackDeletePayload(buf.readBlockPos(), buf.readUUID())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
