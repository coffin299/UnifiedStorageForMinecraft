package com.coffin299.unifiedstorage.storage;

import com.coffin299.unifiedstorage.data.NetworkSavedData;
import com.coffin299.unifiedstorage.filter.FilterEvaluator;
import com.coffin299.unifiedstorage.network.NetworkGraph;
import com.coffin299.unifiedstorage.network.StorageNetwork;
import com.coffin299.unifiedstorage.network.StorageRecord;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * 収納・抽出の唯一の入口。キャッシュは見ず、最新ストレージを操作する。
 */
public final class NetworkTransferService {
    private final VirtualInventoryCache cache;

    public NetworkTransferService(VirtualInventoryCache cache) {
        this.cache = cache;
    }

    public ItemStack insert(MinecraftServer server, UUID networkId, ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack remaining = stack.copy();
        List<LoadedStorage> storages = loadSorted(server, networkId, true);
        // 優先度順に、同一アイテムスロットを先に埋める
        remaining = insertPass(storages, remaining, true);
        remaining = insertPass(storages, remaining, false);
        this.cache.markDirty(networkId);
        markReachableDirty(server, networkId);
        return remaining;
    }

    public ItemStack extract(MinecraftServer server, UUID networkId, ItemStackKey key, int amount) {
        if (key == null || amount <= 0) {
            return ItemStack.EMPTY;
        }
        int remaining = amount;
        ItemStack collected = ItemStack.EMPTY;
        List<LoadedStorage> storages = loadSorted(server, networkId, false);
        for (LoadedStorage loaded : storages) {
            if (remaining <= 0) {
                break;
            }
            if (!FilterEvaluator.canExtract(loaded.record.filter(), loaded.adapter, key.prototype())) {
                continue;
            }
            int available = FilterEvaluator.countMatching(loaded.adapter, key.prototype());
            int allowed = loaded.record.filter().extractableAmount(available, remaining);
            for (int slot = 0; slot < loaded.adapter.getSlots() && allowed > 0; slot++) {
                ItemStack existing = loaded.adapter.getStackInSlot(slot);
                if (!key.matches(existing)) {
                    continue;
                }
                ItemStack taken = loaded.adapter.extractItem(slot, allowed, false);
                if (taken.isEmpty()) {
                    continue;
                }
                if (collected.isEmpty()) {
                    collected = taken.copy();
                } else {
                    collected.grow(taken.getCount());
                }
                remaining -= taken.getCount();
                allowed -= taken.getCount();
            }
        }
        this.cache.markDirty(networkId);
        markReachableDirty(server, networkId);
        return collected;
    }

    /**
     * 失敗時に元へ戻す。戻せなければ false。
     */
    public boolean rollbackInsert(MinecraftServer server, UUID networkId, ItemStack stack) {
        ItemStack leftover = this.insert(server, networkId, stack);
        return leftover.isEmpty();
    }

    private ItemStack insertPass(List<LoadedStorage> storages, ItemStack remaining, boolean matchingOnly) {
        ItemStack current = remaining;
        for (LoadedStorage loaded : storages) {
            if (current.isEmpty()) {
                break;
            }
            if (!FilterEvaluator.canInsert(loaded.record.filter(), loaded.adapter, current)) {
                continue;
            }
            for (int slot = 0; slot < loaded.adapter.getSlots() && !current.isEmpty(); slot++) {
                ItemStack existing = loaded.adapter.getStackInSlot(slot);
                if (matchingOnly) {
                    if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, current)) {
                        continue;
                    }
                } else if (!existing.isEmpty()) {
                    continue;
                }
                current = loaded.adapter.insertItem(slot, current, false);
            }
        }
        return current;
    }

    private List<LoadedStorage> loadSorted(MinecraftServer server, UUID networkId, boolean insert) {
        NetworkSavedData data = NetworkSavedData.get(server);
        List<StorageRecord> records = NetworkGraph.collectStorages(data, networkId);
        List<LoadedStorage> loaded = new ArrayList<>();
        for (StorageRecord record : records) {
            ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, record.dimension()));
            if (level == null || !level.hasChunkAt(record.pos())) {
                continue;
            }
            StorageAdapter adapter = StorageAdapterFactory.create(level, record.pos(), record.side());
            if (adapter == null || !adapter.isValid()) {
                continue;
            }
            loaded.add(new LoadedStorage(record, adapter));
        }
        Comparator<LoadedStorage> comparator = Comparator
                .comparingInt((LoadedStorage s) -> s.record.priority())
                .reversed()
                .thenComparing(s -> s.record.identityKey());
        loaded.sort(comparator);
        return loaded;
    }

    private void markReachableDirty(MinecraftServer server, UUID networkId) {
        for (UUID id : NetworkGraph.reachable(NetworkSavedData.get(server), networkId)) {
            this.cache.markDirty(id);
        }
    }

    private record LoadedStorage(StorageRecord record, StorageAdapter adapter) {
    }
}
