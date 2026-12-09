package com.coffin299.unifiedstorage.network;

import com.coffin299.unifiedstorage.crafting.CraftingPattern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 1つのストレージネットワーク。実アイテムは保持しない。
 */
public final class StorageNetwork {
    private final UUID id;
    private ResourceLocation dimension;
    private BlockPos controllerPos;
    private UUID owner;
    private String name;
    private boolean publiclyAccessible;
    // ネットワーク識別色。RGB 24bit
    private int color;
    private final Map<String, StorageRecord> storages = new LinkedHashMap<>();
    private final Map<String, DeviceRecord> terminals = new LinkedHashMap<>();
    private final Map<String, DeviceRecord> interfaces = new LinkedHashMap<>();
    private final Map<String, DeviceRecord> bridges = new LinkedHashMap<>();
    private final List<UUID> connections = new ArrayList<>();
    private final List<CraftingPattern> patterns = new ArrayList<>();

    public StorageNetwork(UUID id, ResourceLocation dimension, BlockPos controllerPos, UUID owner) {
        this.id = id;
        this.dimension = dimension;
        this.controllerPos = controllerPos.immutable();
        this.owner = owner;
        this.name = "Network";
        this.publiclyAccessible = false;
        this.color = NetworkColor.fromUuid(id);
    }

    public UUID id() {
        return this.id;
    }

    public ResourceLocation dimension() {
        return this.dimension;
    }

    public BlockPos controllerPos() {
        return this.controllerPos;
    }

    public void setControllerPos(BlockPos pos) {
        this.controllerPos = pos.immutable();
    }

    public UUID owner() {
        return this.owner;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
    }

    public String name() {
        return this.name;
    }

    public void setName(String name) {
        this.name = name == null || name.isBlank() ? "Network" : name;
    }

    public boolean publiclyAccessible() {
        return this.publiclyAccessible;
    }

    public void setPubliclyAccessible(boolean publiclyAccessible) {
        this.publiclyAccessible = publiclyAccessible;
    }

    public Map<String, StorageRecord> storages() {
        return this.storages;
    }

    /**
     * サーバースレッド上で取得したストレージ登録の走査用スナップショット。
     * 登録Mapはサーバースレッド専用なので、呼び出し側も同スレッドで取得すること。
     */
    public List<StorageRecord> storageSnapshot() {
        return new ArrayList<>(this.storages.values());
    }

    public Map<String, DeviceRecord> terminals() {
        return this.terminals;
    }

    public Map<String, DeviceRecord> interfaces() {
        return this.interfaces;
    }

    public Map<String, DeviceRecord> bridges() {
        return this.bridges;
    }

    public List<UUID> connections() {
        return this.connections;
    }

    public List<CraftingPattern> patterns() {
        return this.patterns;
    }

    public boolean canAccess(UUID playerId) {
        return this.publiclyAccessible || this.owner.equals(playerId);
    }

    public int color() {
        return this.color;
    }

    public void setColor(int color) {
        this.color = color & 0xFFFFFF;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("id", this.id);
        tag.putString("dimension", this.dimension.toString());
        tag.putInt("x", this.controllerPos.getX());
        tag.putInt("y", this.controllerPos.getY());
        tag.putInt("z", this.controllerPos.getZ());
        tag.putUUID("owner", this.owner);
        tag.putString("name", this.name);
        tag.putBoolean("public", this.publiclyAccessible);
        tag.putInt("color", this.color);
        tag.put("storages", saveMap(this.storages));
        tag.put("terminals", saveDevices(this.terminals));
        tag.put("interfaces", saveDevices(this.interfaces));
        tag.put("bridges", saveDevices(this.bridges));
        ListTag connectionList = new ListTag();
        for (UUID connection : this.connections) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", connection);
            connectionList.add(entry);
        }
        tag.put("connections", connectionList);
        ListTag patternList = new ListTag();
        for (CraftingPattern pattern : this.patterns) {
            patternList.add(pattern.save(registries));
        }
        tag.put("patterns", patternList);
        return tag;
    }

    public static StorageNetwork load(HolderLookup.Provider registries, CompoundTag tag) {
        StorageNetwork network = new StorageNetwork(
                tag.getUUID("id"),
                ResourceLocation.parse(tag.getString("dimension")),
                new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z")),
                tag.getUUID("owner")
        );
        network.name = tag.getString("name");
        network.publiclyAccessible = tag.getBoolean("public");
        // 旧セーブは UUID から色を復元する
        network.color = tag.contains("color") ? tag.getInt("color") : NetworkColor.fromUuid(network.id);
        loadStorages(tag.getList("storages", Tag.TAG_COMPOUND), network.storages);
        loadDevices(tag.getList("terminals", Tag.TAG_COMPOUND), network.terminals);
        loadDevices(tag.getList("interfaces", Tag.TAG_COMPOUND), network.interfaces);
        loadDevices(tag.getList("bridges", Tag.TAG_COMPOUND), network.bridges);
        ListTag connectionList = tag.getList("connections", Tag.TAG_COMPOUND);
        for (int i = 0; i < connectionList.size(); i++) {
            network.connections.add(connectionList.getCompound(i).getUUID("id"));
        }
        ListTag patternList = tag.getList("patterns", Tag.TAG_COMPOUND);
        for (int i = 0; i < patternList.size(); i++) {
            network.patterns.add(CraftingPattern.load(registries, patternList.getCompound(i)));
        }
        return network;
    }

    private static ListTag saveMap(Map<String, StorageRecord> map) {
        ListTag list = new ListTag();
        for (StorageRecord record : map.values()) {
            list.add(record.save());
        }
        return list;
    }

    private static ListTag saveDevices(Map<String, DeviceRecord> map) {
        ListTag list = new ListTag();
        for (DeviceRecord record : map.values()) {
            list.add(record.save());
        }
        return list;
    }

    private static void loadStorages(ListTag list, Map<String, StorageRecord> target) {
        target.clear();
        for (int i = 0; i < list.size(); i++) {
            StorageRecord record = StorageRecord.load(list.getCompound(i));
            target.put(record.identityKey(), record);
        }
    }

    private static void loadDevices(ListTag list, Map<String, DeviceRecord> target) {
        target.clear();
        for (int i = 0; i < list.size(); i++) {
            DeviceRecord record = DeviceRecord.load(list.getCompound(i));
            target.put(record.identityKey(), record);
        }
    }
}
