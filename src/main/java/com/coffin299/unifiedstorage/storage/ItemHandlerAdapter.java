package com.coffin299.unifiedstorage.storage;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * NeoForge IItemHandler 用アダプタ。
 */
public final class ItemHandlerAdapter implements StorageAdapter {
    private final IItemHandler handler;

    public ItemHandlerAdapter(IItemHandler handler) {
        this.handler = handler;
    }

    @Override
    public int getSlots() {
        return this.handler.getSlots();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return this.handler.getStackInSlot(slot);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        // ハンドラ側の挿入結果をそのまま返す
        return this.handler.insertItem(slot, stack, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return this.handler.extractItem(slot, amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        return this.handler.getSlotLimit(slot);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return this.handler.isItemValid(slot, stack);
    }

    @Override
    public boolean isValid() {
        // Capability が取れていれば有効
        return this.handler != null;
    }

    @Override
    public boolean usesCapability() {
        return true;
    }
}
