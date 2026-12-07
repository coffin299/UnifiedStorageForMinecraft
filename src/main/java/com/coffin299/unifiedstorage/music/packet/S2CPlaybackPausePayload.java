package com.coffin299.unifiedstorage.music.packet;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * 再生一時停止。
 */
public record S2CPlaybackPausePayload(UUID sessionId) implements CustomPacketPayload {
    public static final Type<S2CPlaybackPausePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(UnifiedStorage.MOD_ID, "playback_pause")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, S2CPlaybackPausePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeUUID(payload.sessionId),
            buf -> new S2CPlaybackPausePayload(buf.readUUID())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
