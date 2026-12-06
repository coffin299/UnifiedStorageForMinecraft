package com.coffin299.unifiedstorage.network;

/**
 * キャッシュ済みネットワーク統計。
 */
public final class NetworkStats {
    public int registeredStorages;
    public int loadedStorages;
    public int itemTypes;
    public long totalItems;
    public int totalSlots;
    public int usedSlots;
    public int freeSlots;
    public int connections;

    public NetworkStats copy() {
        NetworkStats copy = new NetworkStats();
        copy.registeredStorages = this.registeredStorages;
        copy.loadedStorages = this.loadedStorages;
        copy.itemTypes = this.itemTypes;
        copy.totalItems = this.totalItems;
        copy.totalSlots = this.totalSlots;
        copy.usedSlots = this.usedSlots;
        copy.freeSlots = this.freeSlots;
        copy.connections = this.connections;
        return copy;
    }
}
