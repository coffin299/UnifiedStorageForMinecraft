package com.coffin299.unifiedstorage.network;

import com.coffin299.unifiedstorage.data.NetworkSavedData;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * ネットワークをグラフとして扱い、循環検出と到達集合を求める。
 */
public final class NetworkGraph {
    private NetworkGraph() {
    }

    /**
     * from から to へ辺を足すと循環するか。
     */
    public static boolean wouldCreateCycle(NetworkSavedData data, UUID from, UUID to) {
        if (from.equals(to)) {
            return true;
        }
        // to から辿って from に戻れるなら循環
        return reachable(data, to).contains(from);
    }

    public static Set<UUID> reachable(NetworkSavedData data, UUID start) {
        Set<UUID> visited = new LinkedHashSet<>();
        Deque<UUID> stack = new ArrayDeque<>();
        stack.push(start);
        while (!stack.isEmpty()) {
            UUID current = stack.pop();
            if (!visited.add(current)) {
                continue;
            }
            StorageNetwork network = data.get(current);
            if (network == null) {
                continue;
            }
            for (UUID next : network.connections()) {
                if (!visited.contains(next)) {
                    stack.push(next);
                }
            }
        }
        return visited;
    }

    /**
     * 到達ネットワークのストレージを重複なく集める。
     */
    public static List<StorageRecord> collectStorages(NetworkSavedData data, UUID start) {
        LinkedHashSet<String> seen = new LinkedHashSet<>();
        List<StorageRecord> result = new ArrayList<>();
        for (UUID id : reachable(data, start)) {
            StorageNetwork network = data.get(id);
            if (network == null) {
                continue;
            }
            for (StorageRecord record : network.storages().values()) {
                if (seen.add(record.identityKey())) {
                    result.add(record);
                }
            }
        }
        return result;
    }

    public static boolean connect(NetworkSavedData data, UUID a, UUID b) {
        if (a.equals(b)) {
            return false;
        }
        StorageNetwork left = data.get(a);
        StorageNetwork right = data.get(b);
        if (left == null || right == null) {
            return false;
        }
        // 同一ディメンションのみ
        if (!left.dimension().equals(right.dimension())) {
            return false;
        }
        if (left.connections().contains(b) || right.connections().contains(a)) {
            return false;
        }
        if (wouldCreateCycle(data, a, b)) {
            return false;
        }
        left.connections().add(b);
        right.connections().add(a);
        data.markDirty();
        return true;
    }

    public static boolean disconnect(NetworkSavedData data, UUID a, UUID b) {
        StorageNetwork left = data.get(a);
        StorageNetwork right = data.get(b);
        boolean changed = false;
        if (left != null) {
            changed |= left.connections().remove(b);
        }
        if (right != null) {
            changed |= right.connections().remove(a);
        }
        if (changed) {
            data.markDirty();
        }
        return changed;
    }
}
