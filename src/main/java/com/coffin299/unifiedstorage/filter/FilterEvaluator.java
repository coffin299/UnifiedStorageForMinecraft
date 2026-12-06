package com.coffin299.unifiedstorage.filter;

import com.coffin299.unifiedstorage.storage.ItemStackKey;
import com.coffin299.unifiedstorage.storage.StorageAdapter;
import net.minecraft.world.item.ItemStack;

/**
 * フィルター評価の入口。収納・抽出の両方から呼ぶ。
 */
public final class FilterEvaluator {
    private FilterEvaluator() {
    }

    public static boolean canInsert(StorageFilter filter, StorageAdapter adapter, ItemStack stack) {
        int current = countMatching(adapter, stack);
        return filter.allowsInsert(stack, current);
    }

    public static boolean canExtract(StorageFilter filter, StorageAdapter adapter, ItemStack stack) {
        int current = countMatching(adapter, stack);
        return filter.allowsExtract(stack, current);
    }

    public static int countMatching(StorageAdapter adapter, ItemStack stack) {
        ItemStackKey key = ItemStackKey.of(stack);
        if (key == null) {
            return 0;
        }
        int total = 0;
        for (int slot = 0; slot < adapter.getSlots(); slot++) {
            ItemStack existing = adapter.getStackInSlot(slot);
            if (key.matches(existing)) {
                total += existing.getCount();
            }
        }
        return total;
    }
}
