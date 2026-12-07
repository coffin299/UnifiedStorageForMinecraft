package com.coffin299.unifiedstorage.music.packet;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * 選択音源からレコードを生成する。
 */
public record C2SDiscCreatePayload(BlockPos pos, UUID trackId) implements CustomPacketPayload {
    public static final Type<C2SDiscCreatePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(UnifiedStorage.MOD_ID, "disc_create")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, C2SDiscCreatePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBlockPos(payload.pos);
                buf.writeUUID(payload.trackId);
            },
            buf -> new C2SDiscCreatePayload(buf.readBlockPos(), buf.readUUID())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
