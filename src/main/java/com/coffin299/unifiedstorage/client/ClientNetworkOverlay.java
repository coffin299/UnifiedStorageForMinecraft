package com.coffin299.unifiedstorage.client;

import com.coffin299.unifiedstorage.networkpacket.S2CNetworkOverlayPayload;

import java.util.List;

/**
 * クライアント側のオーバーレイ一覧。
 */
public final class ClientNetworkOverlay {
    private static List<S2CNetworkOverlayPayload.Entry> entries = List.of();

    private ClientNetworkOverlay() {
    }

    public static void accept(S2CNetworkOverlayPayload payload) {
        entries = List.copyOf(payload.entries());
    }

    public static List<S2CNetworkOverlayPayload.Entry> entries() {
        return entries;
    }

    public static void clear() {
        entries = List.of();
    }
}
