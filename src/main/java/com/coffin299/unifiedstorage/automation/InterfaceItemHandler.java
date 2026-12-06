package com.coffin299.unifiedstorage.automation;

import com.coffin299.unifiedstorage.blockentity.StorageInterfaceBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * ホッパー互換ハンドラ。
 * 挿入はバッファへ受け、抽出はバッファから出す。ネットワーク転送は tick 側。
 */
public final class InterfaceItemHandler implements IItemHandler {
    private final StorageInterfaceBlockEntity owner;
    private final ItemStackHandler buffer;

    public InterfaceItemHandler(StorageInterfaceBlockEntity owner, ItemStackHandler buffer) {
        this.owner = owner;
        this.buffer = buffer;
    }

    @Override
    public int getSlots() {
        return this.buffer.getSlots();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return this.buffer.getStackInSlot(slot);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (!this.owner.canImport()) {
            return stack;
        }
        if (!this.owner.matchesInsertFilter(stack)) {
            return stack;
        }
        return this.buffer.insertItem(slot, stack, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (!this.owner.canExport()) {
            return ItemStack.EMPTY;
        }
        ItemStack current = this.buffer.getStackInSlot(slot);
        if (!this.owner.matchesExtractFilter(current)) {
            return ItemStack.EMPTY;
        }
        int limited = Math.min(amount, this.owner.extractAmount());
        return this.buffer.extractItem(slot, limited, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        return this.buffer.getSlotLimit(slot);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return this.owner.canImport() && this.owner.matchesInsertFilter(stack);
    }
}
