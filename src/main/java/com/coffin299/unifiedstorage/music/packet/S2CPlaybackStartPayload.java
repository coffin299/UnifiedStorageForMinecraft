package com.coffin299.unifiedstorage.music.packet;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * 再生セッション開始。
 */
public record S2CPlaybackStartPayload(
        UUID sessionId,
        BlockPos jukeboxPos,
        int entityId,
        UUID trackId,
        int sampleRate,
        int channels,
        int startSample,
        int range
) implements CustomPacketPayload {
    public static final Type<S2CPlaybackStartPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(UnifiedStorage.MOD_ID, "playback_start")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, S2CPlaybackStartPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUUID(payload.sessionId);
                buf.writeBlockPos(payload.jukeboxPos);
                // -1 はブロック設置。それ以外は追従するエンティティ
                buf.writeVarInt(payload.entityId);
                buf.writeUUID(payload.trackId);
                buf.writeVarInt(payload.sampleRate);
                buf.writeVarInt(payload.channels);
                buf.writeVarInt(payload.startSample);
                buf.writeVarInt(payload.range);
            },
            buf -> new S2CPlaybackStartPayload(
                    buf.readUUID(),
                    buf.readBlockPos(),
                    buf.readVarInt(),
                    buf.readUUID(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
