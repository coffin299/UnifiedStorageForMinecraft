package com.coffin299.unifiedstorage.storage;

import com.coffin299.unifiedstorage.data.NetworkSavedData;
import com.coffin299.unifiedstorage.filter.FilterEvaluator;
import com.coffin299.unifiedstorage.network.NetworkGraph;
import com.coffin299.unifiedstorage.network.NetworkStats;
import com.coffin299.unifiedstorage.network.StorageNetwork;
import com.coffin299.unifiedstorage.network.StorageRecord;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 表示用キャッシュ。操作時は最新ストレージを再確認する。
 */
public final class VirtualInventoryCache {
    private final Map<UUID, Snapshot> snapshots = new LinkedHashMap<>();

    public Snapshot getOrRebuild(MinecraftServer server, UUID networkId, boolean force) {
        Snapshot current = this.snapshots.get(networkId);
        if (current != null && !force && !current.dirty) {
            return current;
        }
        Snapshot rebuilt = rebuild(server, networkId);
        this.snapshots.put(networkId, rebuilt);
        return rebuilt;
    }

    public void markDirty(UUID networkId) {
        Snapshot snapshot = this.snapshots.get(networkId);
        if (snapshot != null) {
            snapshot.dirty = true;
        }
    }

    public void markAllDirty() {
        for (Snapshot snapshot : this.snapshots.values()) {
            snapshot.dirty = true;
        }
    }

    private Snapshot rebuild(MinecraftServer server, UUID networkId) {
        Snapshot snapshot = new Snapshot();
        NetworkSavedData data = NetworkSavedData.get(server);
        StorageNetwork network = data.get(networkId);
        if (network == null) {
            snapshot.dirty = false;
            return snapshot;
        }
        List<StorageRecord> records = NetworkGraph.collectStorages(data, networkId);
        snapshot.stats.registeredStorages = records.size();
        snapshot.stats.connections = NetworkGraph.reachable(data, networkId).size() - 1;
        Map<ItemStackKey, VirtualInventoryEntry> merged = new LinkedHashMap<>();
        for (StorageRecord record : records) {
            ServerLevel level = server.getLevel(net.minecraft.resources.ResourceKey.create(
                    net.minecraft.core.registries.Registries.DIMENSION,
                    record.dimension()
            ));
            StorageStatus status = StorageAdapterFactory.status(level, record.pos());
            snapshot.storageStatus.put(record.identityKey(), status);
            if (status != StorageStatus.LOADED) {
                continue;
            }
            snapshot.stats.loadedStorages++;
            StorageAdapter adapter = StorageAdapterFactory.create(level, record.pos(), record.side());
            if (adapter == null) {
                continue;
            }
            snapshot.stats.totalSlots += adapter.getSlots();
            for (int slot = 0; slot < adapter.getSlots(); slot++) {
                ItemStack stack = adapter.getStackInSlot(slot);
                if (stack.isEmpty()) {
                    snapshot.stats.freeSlots++;
                    continue;
                }
                snapshot.stats.usedSlots++;
                snapshot.stats.totalItems += stack.getCount();
                ItemStackKey key = ItemStackKey.of(stack);
                VirtualInventoryEntry entry = merged.get(key);
                if (entry == null) {
                    merged.put(key, new VirtualInventoryEntry(key, stack.getCount()));
                } else {
                    entry.add(stack.getCount());
                }
            }
        }
        snapshot.entries.addAll(merged.values());
        snapshot.stats.itemTypes = snapshot.entries.size();
        snapshot.dirty = false;
        return snapshot;
    }

    public static final class Snapshot {
        public final List<VirtualInventoryEntry> entries = new ArrayList<>();
        public final Map<String, StorageStatus> storageStatus = new LinkedHashMap<>();
        public final NetworkStats stats = new NetworkStats();
        public boolean dirty = true;
    }

    public ResourceLocation dummy() {
        return ResourceLocation.fromNamespaceAndPath("unifiedstorage", "cache");
    }
}
