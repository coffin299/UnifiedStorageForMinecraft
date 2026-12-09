package com.coffin299.unifiedstorage.automation;

import com.coffin299.unifiedstorage.blockentity.NetworkChestBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** Exposes only items already pulled into the export chest's five output slots. */
public final class NetworkExportItemHandler implements IItemHandler {
    private final NetworkChestBlockEntity owner;
    public NetworkExportItemHandler(NetworkChestBlockEntity owner) { this.owner = owner; }
    @Override public int getSlots() { return 5; }
    @Override public ItemStack getStackInSlot(int slot) { return owner.output().getStackInSlot(slot); }
    @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return stack; }
    @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return owner.output().extractItem(slot, amount, simulate); }
    @Override public int getSlotLimit(int slot) { return 64; }
    @Override public boolean isItemValid(int slot, ItemStack stack) { return false; }
}
