package com.coffin299.unifiedstorage.networkpacket;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * 登録チェストの加算オーバーレイ同期。
 */
public record S2CNetworkOverlayPayload(List<Entry> entries) implements CustomPacketPayload {
    public static final Type<S2CNetworkOverlayPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(UnifiedStorage.MOD_ID, "network_overlay")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, S2CNetworkOverlayPayload> STREAM_CODEC = StreamCodec.of(
            S2CNetworkOverlayPayload::write,
            S2CNetworkOverlayPayload::read
    );

    private static void write(RegistryFriendlyByteBuf buf, S2CNetworkOverlayPayload payload) {
        buf.writeVarInt(payload.entries.size());
        for (Entry entry : payload.entries) {
            buf.writeBlockPos(entry.pos);
            buf.writeInt(entry.color);
        }
    }

    private static S2CNetworkOverlayPayload read(RegistryFriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<Entry> entries = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            entries.add(new Entry(buf.readBlockPos(), buf.readInt()));
        }
        return new S2CNetworkOverlayPayload(entries);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record Entry(BlockPos pos, int color) {
    }
}
