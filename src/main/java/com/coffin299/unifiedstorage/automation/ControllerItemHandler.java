package com.coffin299.unifiedstorage.automation;

import com.coffin299.unifiedstorage.blockentity.StorageControllerBlockEntity;
import com.coffin299.unifiedstorage.network.NetworkRuntime;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Controller をホッパーから触れる搬入口。実アイテムはネットワークのストレージへ入れる。
 */
public final class ControllerItemHandler implements IItemHandler {
    private final StorageControllerBlockEntity owner;

    public ControllerItemHandler(StorageControllerBlockEntity owner) {
        this.owner = owner;
    }

    @Override
    public int getSlots() {
        // ホッパーは先頭スロットへ入れる
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !(this.owner.getLevel() instanceof ServerLevel level)) {
            return stack;
        }
        if (this.owner.getNetworkId() == null) {
            return stack;
        }
        if (simulate) {
            // シミュレーションでは受け入れ可能として扱う。実挿入時に余りを返す
            return ItemStack.EMPTY;
        }
        return NetworkRuntime.transfer().insert(level.getServer(), this.owner.getNetworkId(), stack.copy());
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        // 搬出は GUI 操作に限定する
        return ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return !stack.isEmpty();
    }
}
