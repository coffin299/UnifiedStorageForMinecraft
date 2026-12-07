package com.coffin299.unifiedstorage.music.packet;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * 再生再開。
 */
public record S2CPlaybackResumePayload(UUID sessionId, int sampleIndex) implements CustomPacketPayload {
    public static final Type<S2CPlaybackResumePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(UnifiedStorage.MOD_ID, "playback_resume")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, S2CPlaybackResumePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUUID(payload.sessionId);
                buf.writeVarInt(payload.sampleIndex);
            },
            buf -> new S2CPlaybackResumePayload(buf.readUUID(), buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
