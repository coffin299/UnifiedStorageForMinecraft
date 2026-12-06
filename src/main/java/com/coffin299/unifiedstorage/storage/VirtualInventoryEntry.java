package com.coffin299.unifiedstorage.storage;

/**
 * GUI 表示用の仮想エントリ。キャッシュ専用。
 */
public final class VirtualInventoryEntry {
    private final ItemStackKey key;
    private long count;

    public VirtualInventoryEntry(ItemStackKey key, long count) {
        this.key = key;
        this.count = count;
    }

    public ItemStackKey key() {
        return this.key;
    }

    public long count() {
        return this.count;
    }

    public void add(long amount) {
        this.count += amount;
    }
}
