package com.coffin299.unifiedstorage.network;

import com.coffin299.unifiedstorage.data.NetworkSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;

import java.util.UUID;

/**
 * 座標から所属ネットワークを探す。
 */
public final class NetworkLookup {
    private NetworkLookup() {
    }

    public static StorageNetwork findByController(MinecraftServer server, ResourceLocation dimension, BlockPos pos) {
        NetworkSavedData data = NetworkSavedData.get(server);
        for (StorageNetwork network : data.all()) {
            if (network.dimension().equals(dimension) && network.controllerPos().equals(pos)) {
                return network;
            }
        }
        return null;
    }

    public static StorageNetwork findByTerminal(MinecraftServer server, ResourceLocation dimension, BlockPos pos) {
        return findDevice(server, dimension, pos, true, false, false);
    }

    public static StorageNetwork findByInterface(MinecraftServer server, ResourceLocation dimension, BlockPos pos) {
        return findDevice(server, dimension, pos, false, true, false);
    }

    public static StorageNetwork findByBridge(MinecraftServer server, ResourceLocation dimension, BlockPos pos) {
        return findDevice(server, dimension, pos, false, false, true);
    }

    public static StorageNetwork findByAnyDevice(MinecraftServer server, ResourceLocation dimension, BlockPos pos) {
        StorageNetwork network = findByController(server, dimension, pos);
        if (network != null) {
            return network;
        }
        network = findByTerminal(server, dimension, pos);
        if (network != null) {
            return network;
        }
        network = findByInterface(server, dimension, pos);
        if (network != null) {
            return network;
        }
        return findByBridge(server, dimension, pos);
    }

    public static StorageNetwork get(MinecraftServer server, UUID id) {
        return NetworkSavedData.get(server).get(id);
    }

    private static StorageNetwork findDevice(
            MinecraftServer server,
            ResourceLocation dimension,
            BlockPos pos,
            boolean terminal,
            boolean iface,
            boolean bridge
    ) {
        String key = dimension + "@" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
        for (StorageNetwork network : NetworkSavedData.get(server).all()) {
            if (terminal && network.terminals().containsKey(key)) {
                return network;
            }
            if (iface && network.interfaces().containsKey(key)) {
                return network;
            }
            if (bridge && network.bridges().containsKey(key)) {
                return network;
            }
            // Crafting Terminal も Terminal Registry に入れる
            if (terminal && network.terminals().containsKey(key)) {
                return network;
            }
        }
        return null;
    }
}
