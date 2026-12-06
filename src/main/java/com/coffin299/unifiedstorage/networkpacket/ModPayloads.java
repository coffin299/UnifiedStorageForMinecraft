package com.coffin299.unifiedstorage.networkpacket;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Payload 登録。
 */
public final class ModPayloads {
    private ModPayloads() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(C2STerminalPayload.TYPE, C2STerminalPayload.STREAM_CODEC, ServerPayloadHandler::handle);
        registrar.playToClient(S2CTerminalSyncPayload.TYPE, S2CTerminalSyncPayload.STREAM_CODEC, ClientPayloadHandler::handle);
        registrar.playToClient(S2CNetworkOverlayPayload.TYPE, S2CNetworkOverlayPayload.STREAM_CODEC, ClientPayloadHandler::handleOverlay);
    }
}
