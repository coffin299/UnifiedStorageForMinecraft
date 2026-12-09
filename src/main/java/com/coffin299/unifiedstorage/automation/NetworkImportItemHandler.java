package com.coffin299.unifiedstorage.automation;

import com.coffin299.unifiedstorage.blockentity.NetworkChestBlockEntity;
import com.coffin299.unifiedstorage.network.NetworkLookup;
import com.coffin299.unifiedstorage.network.NetworkRuntime;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** External insertion goes straight into the linked network. */
public final class NetworkImportItemHandler implements IItemHandler {
    private final NetworkChestBlockEntity owner;
    public NetworkImportItemHandler(NetworkChestBlockEntity owner) { this.owner = owner; }
    @Override public int getSlots() { return 1; }
    @Override public ItemStack getStackInSlot(int slot) { return ItemStack.EMPTY; }
    @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !(owner.getLevel() instanceof ServerLevel level)) return stack;
        var network = NetworkLookup.findByInterface(level.getServer(), level.dimension().location(), owner.getBlockPos());
        if (network == null) return stack;
        if (simulate) return ItemStack.EMPTY;
        return NetworkRuntime.transfer().insert(level.getServer(), network.id(), stack.copy());
    }
    @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
    @Override public int getSlotLimit(int slot) { return 64; }
    @Override public boolean isItemValid(int slot, ItemStack stack) { return !stack.isEmpty(); }
}
