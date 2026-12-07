package com.coffin299.unifiedstorage.music.packet;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 共有ライブラリ検索。
 */
public record C2SLibraryQueryPayload(
        BlockPos pos,
        String titleQuery,
        String artistQuery,
        int page
) implements CustomPacketPayload {
    public static final Type<C2SLibraryQueryPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(UnifiedStorage.MOD_ID, "library_query")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, C2SLibraryQueryPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBlockPos(payload.pos);
                buf.writeUtf(payload.titleQuery, 64);
                buf.writeUtf(payload.artistQuery, 64);
                buf.writeVarInt(payload.page);
            },
            buf -> new C2SLibraryQueryPayload(buf.readBlockPos(), buf.readUtf(64), buf.readUtf(64), buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
