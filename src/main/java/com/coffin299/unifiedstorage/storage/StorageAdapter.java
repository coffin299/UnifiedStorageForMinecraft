package com.coffin299.unifiedstorage.storage;

import net.minecraft.world.item.ItemStack;

/**
 * 異なるインベントリを統一操作するアダプタ。
 */
public interface StorageAdapter {
    int getSlots();

    ItemStack getStackInSlot(int slot);

    /**
     * 挿入。remainder を返す。simulate=true なら実変更しない。
     */
    ItemStack insertItem(int slot, ItemStack stack, boolean simulate);

    /**
     * 抽出。simulate=true なら実変更しない。
     */
    ItemStack extractItem(int slot, int amount, boolean simulate);

    int getSlotLimit(int slot);

    boolean isItemValid(int slot, ItemStack stack);

    /**
     * 対象がまだ有効か。
     */
    boolean isValid();

    /**
     * Capability 経由か。
     */
    boolean usesCapability();
}
