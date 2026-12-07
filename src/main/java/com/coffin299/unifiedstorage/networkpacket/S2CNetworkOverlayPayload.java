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
 * 登録チェストの加算オーバーレイと、Linker 照準用の所属同期。
 */
public record S2CNetworkOverlayPayload(List<Entry> entries, List<Membership> memberships) implements CustomPacketPayload {
    public static final Type<S2CNetworkOverlayPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(UnifiedStorage.MOD_ID, "network_overlay")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, S2CNetworkOverlayPayload> STREAM_CODEC = StreamCodec.of(
            S2CNetworkOverlayPayload::write,
            S2CNetworkOverlayPayload::read
    );

    private static void write(RegistryFriendlyByteBuf buf, S2CNetworkOverlayPayload payload) {
        // オーバーレイ座標と色を先に書く
        buf.writeVarInt(payload.entries.size());
        for (Entry entry : payload.entries) {
            buf.writeBlockPos(entry.pos);
            buf.writeInt(entry.color);
        }
        // 照準表示用の所属を続けて書く
        buf.writeVarInt(payload.memberships.size());
        for (Membership membership : payload.memberships) {
            buf.writeBlockPos(membership.pos);
            buf.writeUtf(membership.name);
            buf.writeInt(membership.color);
        }
    }

    private static S2CNetworkOverlayPayload read(RegistryFriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<Entry> entries = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            entries.add(new Entry(buf.readBlockPos(), buf.readInt()));
        }
        int membershipSize = buf.readVarInt();
        List<Membership> memberships = new ArrayList<>(membershipSize);
        for (int i = 0; i < membershipSize; i++) {
            memberships.add(new Membership(buf.readBlockPos(), buf.readUtf(), buf.readInt()));
        }
        return new S2CNetworkOverlayPayload(entries, memberships);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record Entry(BlockPos pos, int color) {
    }

    /**
     * 座標が属するネットワーク名。未所属は送らない。
     */
    public record Membership(BlockPos pos, String name, int color) {
    }
}
