package com.coffin299.unifiedstorage.network;

import com.coffin299.unifiedstorage.storage.NetworkTransferService;
import com.coffin299.unifiedstorage.storage.VirtualInventoryCache;

/**
 * サーバー実行時の共有サービス。
 */
public final class NetworkRuntime {
    private static final VirtualInventoryCache CACHE = new VirtualInventoryCache();
    private static final NetworkTransferService TRANSFER = new NetworkTransferService(CACHE);

    private NetworkRuntime() {
    }

    public static VirtualInventoryCache cache() {
        return CACHE;
    }

    public static NetworkTransferService transfer() {
        return TRANSFER;
    }
}
