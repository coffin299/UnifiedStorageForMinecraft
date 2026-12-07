package com.coffin299.unifiedstorage.networkpacket;

import com.coffin299.unifiedstorage.UnifiedStorage;
import com.coffin299.unifiedstorage.crafting.CraftingPattern;
import com.coffin299.unifiedstorage.filter.StorageFilter;
import com.coffin299.unifiedstorage.network.NetworkStats;
import com.coffin299.unifiedstorage.storage.ItemStackKey;
import com.coffin299.unifiedstorage.storage.StorageStatus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 表示用同期。ページ単位で送り 1MiB 制限を守る。
 */
public record S2CTerminalSyncPayload(
        UUID networkId,
        String networkName,
        boolean publiclyAccessible,
        String ownerName,
        int page,
        int pageCount,
        int storageCount,
        int itemCount,
        List<SyncedEntry> entries,
        List<SyncedStorage> storages,
        List<UUID> connections,
        List<CraftingPattern> patterns,
        NetworkStats stats,
        String missingCraft,
        int color
) implements CustomPacketPayload {
    public static final Type<S2CTerminalSyncPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(UnifiedStorage.MOD_ID, "terminal_sync")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, S2CTerminalSyncPayload> STREAM_CODEC = StreamCodec.of(
            S2CTerminalSyncPayload::write,
            S2CTerminalSyncPayload::read
    );

    private static void write(RegistryFriendlyByteBuf buf, S2CTerminalSyncPayload payload) {
        buf.writeUUID(payload.networkId);
        buf.writeUtf(payload.networkName);
        buf.writeBoolean(payload.publiclyAccessible);
        buf.writeUtf(payload.ownerName);
        buf.writeVarInt(payload.page);
        buf.writeVarInt(payload.pageCount);
        buf.writeVarInt(payload.storageCount);
        buf.writeVarInt(payload.itemCount);
        buf.writeVarInt(payload.entries.size());
        for (SyncedEntry entry : payload.entries) {
            ItemStackKey.write(buf, entry.key);
            buf.writeVarLong(entry.count);
        }
        buf.writeVarInt(payload.storages.size());
        for (SyncedStorage storage : payload.storages) {
            buf.writeUtf(storage.dimension);
            buf.writeBlockPos(storage.pos);
            buf.writeVarInt(storage.priority);
            buf.writeEnum(storage.status);
            buf.writeVarInt(storage.slots);
            buf.writeVarInt(storage.used);
            storage.filter.write(buf);
        }
        buf.writeVarInt(payload.connections.size());
        for (UUID id : payload.connections) {
            buf.writeUUID(id);
        }
        buf.writeVarInt(payload.patterns.size());
        for (CraftingPattern pattern : payload.patterns) {
            pattern.write(buf);
        }
        buf.writeVarInt(payload.stats.registeredStorages);
        buf.writeVarInt(payload.stats.loadedStorages);
        buf.writeVarInt(payload.stats.itemTypes);
        buf.writeVarLong(payload.stats.totalItems);
        buf.writeVarInt(payload.stats.totalSlots);
        buf.writeVarInt(payload.stats.usedSlots);
        buf.writeVarInt(payload.stats.freeSlots);
        buf.writeVarInt(payload.stats.connections);
        buf.writeUtf(payload.missingCraft == null ? "" : payload.missingCraft);
        // ネットワーク識別色
        buf.writeInt(payload.color);
    }

    private static S2CTerminalSyncPayload read(RegistryFriendlyByteBuf buf) {
        UUID networkId = buf.readUUID();
        String name = buf.readUtf();
        boolean pub = buf.readBoolean();
        String owner = buf.readUtf();
        int page = buf.readVarInt();
        int pageCount = buf.readVarInt();
        int storageCount = buf.readVarInt();
        int itemCount = buf.readVarInt();
        int entrySize = buf.readVarInt();
        List<SyncedEntry> entries = new ArrayList<>();
        for (int i = 0; i < entrySize; i++) {
            entries.add(new SyncedEntry(ItemStackKey.read(buf), buf.readVarLong()));
        }
        int storageSize = buf.readVarInt();
        List<SyncedStorage> storages = new ArrayList<>();
        for (int i = 0; i < storageSize; i++) {
            SyncedStorage storage = new SyncedStorage();
            storage.dimension = buf.readUtf();
            storage.pos = buf.readBlockPos();
            storage.priority = buf.readVarInt();
            storage.status = buf.readEnum(StorageStatus.class);
            storage.slots = buf.readVarInt();
            storage.used = buf.readVarInt();
            storage.filter = StorageFilter.read(buf);
            storages.add(storage);
        }
        int connectionSize = buf.readVarInt();
        List<UUID> connections = new ArrayList<>();
        for (int i = 0; i < connectionSize; i++) {
            connections.add(buf.readUUID());
        }
        int patternSize = buf.readVarInt();
        List<CraftingPattern> patterns = new ArrayList<>();
        for (int i = 0; i < patternSize; i++) {
            patterns.add(CraftingPattern.read(buf));
        }
        NetworkStats stats = new NetworkStats();
        stats.registeredStorages = buf.readVarInt();
        stats.loadedStorages = buf.readVarInt();
        stats.itemTypes = buf.readVarInt();
        stats.totalItems = buf.readVarLong();
        stats.totalSlots = buf.readVarInt();
        stats.usedSlots = buf.readVarInt();
        stats.freeSlots = buf.readVarInt();
        stats.connections = buf.readVarInt();
        String missing = buf.readUtf();
        int color = buf.readInt();
        return new S2CTerminalSyncPayload(
                networkId, name, pub, owner, page, pageCount, storageCount, itemCount,
                entries, storages, connections, patterns, stats, missing, color
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record SyncedEntry(ItemStackKey key, long count) {
    }

    public static final class SyncedStorage {
        public String dimension;
        public net.minecraft.core.BlockPos pos;
        public int priority;
        public StorageStatus status;
        public int slots;
        public int used;
        public StorageFilter filter;
    }
}
