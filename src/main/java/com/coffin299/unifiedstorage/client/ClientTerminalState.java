package com.coffin299.unifiedstorage.client;

import com.coffin299.unifiedstorage.networkpacket.S2CTerminalSyncPayload;

/**
 * クライアント表示用の最新同期データ。
 */
public final class ClientTerminalState {
    private static S2CTerminalSyncPayload last;

    private ClientTerminalState() {
    }

    public static void accept(S2CTerminalSyncPayload payload) {
        last = payload;
    }

    public static S2CTerminalSyncPayload last() {
        return last;
    }
}
