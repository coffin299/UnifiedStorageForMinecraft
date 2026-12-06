package com.coffin299.unifiedstorage.menu;

import com.coffin299.unifiedstorage.blockentity.StorageInterfaceBlockEntity;
import com.coffin299.unifiedstorage.network.NetworkLookup;
import com.coffin299.unifiedstorage.network.StorageNetwork;
import com.coffin299.unifiedstorage.registry.ModBlocks;
import com.coffin299.unifiedstorage.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.UUID;

/**
 * Interface 設定用 Menu。バッファも表示する。
 */
public class StorageInterfaceMenu extends AbstractContainerMenu {
    private final BlockPos pos;
    private final UUID networkId;
    private final ContainerLevelAccess access;
    private final StorageInterfaceBlockEntity blockEntity;

    public StorageInterfaceMenu(int containerId, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInv, buf.readBlockPos(), buf.readUUID());
    }

    public StorageInterfaceMenu(int containerId, Inventory playerInv, BlockPos pos, UUID networkId) {
        super(ModMenus.STORAGE_INTERFACE.get(), containerId);
        this.pos = pos;
        this.networkId = networkId;
        this.access = playerInv.player.level().isClientSide
                ? ContainerLevelAccess.NULL
                : ContainerLevelAccess.create(playerInv.player.level(), pos);
        StorageInterfaceBlockEntity be = null;
        if (playerInv.player.level().getBlockEntity(pos) instanceof StorageInterfaceBlockEntity found) {
            be = found;
        }
        this.blockEntity = be;
        ItemStackHandler handler = be != null ? be.buffer() : new ItemStackHandler(9);
        for (int i = 0; i < 9; i++) {
            this.addSlot(new SlotItemHandler(handler, i, 8 + i * 18, 36));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, 8 + col * 18, 142));
        }
    }

    public BlockPos pos() {
        return this.pos;
    }

    public UUID networkId() {
        return this.networkId;
    }

    public StorageInterfaceBlockEntity blockEntity() {
        return this.blockEntity;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack original = slot.getItem().copy();
        if (index < 9) {
            if (!this.moveItemStackTo(slot.getItem(), 9, 45, true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(slot.getItem(), 0, 9, false)) {
            return ItemStack.EMPTY;
        }
        if (slot.getItem().isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        if (player.level().isClientSide) {
            return true;
        }
        boolean near = AbstractContainerMenu.stillValid(this.access, player, ModBlocks.STORAGE_INTERFACE.get());
        if (!near || !(player instanceof ServerPlayer serverPlayer)) {
            return near;
        }
        StorageNetwork network = NetworkLookup.get(serverPlayer.server, this.networkId);
        return network != null && network.canAccess(player.getUUID());
    }
}
