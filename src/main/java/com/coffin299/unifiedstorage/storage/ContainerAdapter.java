package com.coffin299.unifiedstorage.storage;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * Capability が無い Container 向けフォールバック。
 */
public final class ContainerAdapter implements StorageAdapter {
    private final Container container;

    public ContainerAdapter(Container container) {
        this.container = container;
    }

    @Override
    public int getSlots() {
        return this.container.getContainerSize();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return this.container.getItem(slot);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        // 空や無効スロットは入れない
        if (stack.isEmpty() || !this.isItemValid(slot, stack)) {
            return stack;
        }
        ItemStack existing = this.container.getItem(slot);
        int limit = Math.min(this.getSlotLimit(slot), stack.getMaxStackSize());
        if (existing.isEmpty()) {
            // 空きスロットへ入れる
            int inserted = Math.min(limit, stack.getCount());
            if (!simulate) {
                ItemStack placed = stack.copy();
                placed.setCount(inserted);
                this.container.setItem(slot, placed);
                this.container.setChanged();
            }
            ItemStack remainder = stack.copy();
            remainder.shrink(inserted);
            return remainder;
        }
        // 同一アイテム以外は重ねない
        if (!ItemStack.isSameItemSameComponents(existing, stack)) {
            return stack;
        }
        int space = limit - existing.getCount();
        if (space <= 0) {
            return stack;
        }
        int inserted = Math.min(space, stack.getCount());
        if (!simulate) {
            existing.grow(inserted);
            this.container.setChanged();
        }
        ItemStack remainder = stack.copy();
        remainder.shrink(inserted);
        return remainder;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack existing = this.container.getItem(slot);
        if (existing.isEmpty()) {
            return ItemStack.EMPTY;
        }
        // 要求量と現在量の小さい方を取る
        int extracted = Math.min(amount, existing.getCount());
        ItemStack result = existing.copy();
        result.setCount(extracted);
        if (!simulate) {
            existing.shrink(extracted);
            if (existing.isEmpty()) {
                this.container.setItem(slot, ItemStack.EMPTY);
            }
            this.container.setChanged();
        }
        return result;
    }

    @Override
    public int getSlotLimit(int slot) {
        return this.container.getMaxStackSize();
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return this.container.canPlaceItem(slot, stack);
    }

    @Override
    public boolean isValid() {
        return this.container != null;
    }

    @Override
    public boolean usesCapability() {
        return false;
    }
}
