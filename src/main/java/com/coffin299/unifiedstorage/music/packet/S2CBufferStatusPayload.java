package com.coffin299.unifiedstorage.music.packet;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * クライアントバッファ状態の通知用。サーバーは送信のみ。
 */
public record S2CBufferStatusPayload(UUID sessionId, int bufferedSamples) implements CustomPacketPayload {
    public static final Type<S2CBufferStatusPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(UnifiedStorage.MOD_ID, "buffer_status")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, S2CBufferStatusPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUUID(payload.sessionId);
                buf.writeVarInt(payload.bufferedSamples);
            },
            buf -> new S2CBufferStatusPayload(buf.readUUID(), buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
