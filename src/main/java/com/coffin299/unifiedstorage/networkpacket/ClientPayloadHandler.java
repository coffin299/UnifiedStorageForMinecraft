package com.coffin299.unifiedstorage.networkpacket;

import com.coffin299.unifiedstorage.client.ClientNetworkOverlay;
import com.coffin299.unifiedstorage.client.ClientTerminalState;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * クライアント側同期受信。
 */
public final class ClientPayloadHandler {
    private ClientPayloadHandler() {
    }

    public static void handle(S2CTerminalSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientTerminalState.accept(payload));
    }

    public static void handleOverlay(S2CNetworkOverlayPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientNetworkOverlay.accept(payload));
    }
}
