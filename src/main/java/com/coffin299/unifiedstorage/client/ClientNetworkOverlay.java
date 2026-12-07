package com.coffin299.unifiedstorage.client;

import com.coffin299.unifiedstorage.networkpacket.S2CNetworkOverlayPayload;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * クライアント側のオーバーレイ一覧と所属一覧。
 */
public final class ClientNetworkOverlay {
    private static List<S2CNetworkOverlayPayload.Entry> entries = List.of();
    private static List<S2CNetworkOverlayPayload.Membership> memberships = List.of();

    private ClientNetworkOverlay() {
    }

    public static void accept(S2CNetworkOverlayPayload payload) {
        // 描画用と照準用を同時に差し替える
        entries = List.copyOf(payload.entries());
        memberships = List.copyOf(payload.memberships());
    }

    public static List<S2CNetworkOverlayPayload.Entry> entries() {
        return entries;
    }

    /**
     * 指定座標の所属を返す。無ければ null。
     */
    @Nullable
    public static S2CNetworkOverlayPayload.Membership find(BlockPos pos) {
        for (S2CNetworkOverlayPayload.Membership membership : memberships) {
            if (membership.pos().equals(pos)) {
                return membership;
            }
        }
        return null;
    }

    public static void clear() {
        entries = List.of();
        memberships = List.of();
    }
}
