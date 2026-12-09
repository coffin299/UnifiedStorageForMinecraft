package com.coffin299.unifiedstorage.data;

import com.coffin299.unifiedstorage.network.StorageNetwork;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * ワールド永続のネットワーク台帳。アイテムデータは保存しない。
 */
public final class NetworkSavedData extends SavedData {
    public static final String NAME = "unifiedstorage_networks";
    private final Map<UUID, StorageNetwork> networks = new LinkedHashMap<>();

    public static NetworkSavedData get(MinecraftServer server) {
        // 複数ディメンション共有のため Overworld に置く
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(NetworkSavedData::new, NetworkSavedData::load),
                NAME
        );
    }

    public static NetworkSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        NetworkSavedData data = new NetworkSavedData();
        ListTag list = tag.getList("networks", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            StorageNetwork network = StorageNetwork.load(registries, list.getCompound(i));
            data.networks.put(network.id(), network);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (StorageNetwork network : this.networks.values()) {
            list.add(network.save(registries));
        }
        tag.put("networks", list);
        return tag;
    }

    public StorageNetwork get(UUID id) {
        return this.networks.get(id);
    }

    public Collection<StorageNetwork> all() {
        // 内部 LinkedHashMap のビューを公開すると、呼び出し側の走査中に
        // put/remove された際 CME になる。呼び出し元の走査用にコピーを返す。
        return List.copyOf(this.networks.values());
    }

    public void put(StorageNetwork network) {
        this.networks.put(network.id(), network);
        this.setDirty();
    }

    public void remove(UUID id) {
        this.networks.remove(id);
        this.setDirty();
    }

    public void markDirty() {
        this.setDirty();
    }
}
