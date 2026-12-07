package com.coffin299.unifiedstorage.client;

import com.coffin299.unifiedstorage.networkpacket.S2CTerminalSyncPayload;

/**
 * クライアント表示用の最新同期データ。
 */
public final class ClientTerminalState {
    private static S2CTerminalSyncPayload last;
    // 0=一覧 1=倉庫 2=ネットワーク
    private static int tab;
    // 一覧の段数。GUI を開き直しても維持する
    private static int rows = 6;

    private ClientTerminalState() {
    }

    public static void accept(S2CTerminalSyncPayload payload) {
        last = payload;
    }

    public static S2CTerminalSyncPayload last() {
        return last;
    }

    public static int tab() {
        return tab;
    }

    public static void setTab(int value) {
        tab = value;
    }

    public static int rows() {
        return rows;
    }

    public static void setRows(int value) {
        rows = value;
        ControllerGuiLayout.setRows(value);
    }
}
