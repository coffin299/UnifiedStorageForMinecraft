package com.coffin299.unifiedstorage.music.packet;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * リスナー参加。
 */
public record S2CListenerJoinPayload(UUID sessionId, UUID playerId) implements CustomPacketPayload {
    public static final Type<S2CListenerJoinPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(UnifiedStorage.MOD_ID, "listener_join")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, S2CListenerJoinPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUUID(payload.sessionId);
                buf.writeUUID(payload.playerId);
            },
            buf -> new S2CListenerJoinPayload(buf.readUUID(), buf.readUUID())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
