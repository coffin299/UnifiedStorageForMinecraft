package com.coffin299.unifiedstorage.menu;

import com.coffin299.unifiedstorage.network.NetworkLookup;
import com.coffin299.unifiedstorage.network.StorageNetwork;
import com.coffin299.unifiedstorage.networkpacket.ServerPayloadHandler;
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

import java.util.UUID;

/**
 * 仮想インベントリ用 Menu。実スロットはプレイヤーインベントリのみ。
 */
public class StorageTerminalMenu extends AbstractContainerMenu {
    private final BlockPos pos;
    private final UUID networkId;
    private final ContainerLevelAccess access;
    private final ServerPayloadHandler.ViewState view = new ServerPayloadHandler.ViewState();

    public StorageTerminalMenu(int containerId, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInv, buf.readBlockPos(), buf.readUUID());
    }

    public StorageTerminalMenu(int containerId, Inventory playerInv, BlockPos pos, UUID networkId) {
        super(ModMenus.STORAGE_TERMINAL.get(), containerId);
        this.pos = pos;
        this.networkId = networkId;
        this.access = playerInv.player.level().isClientSide
                ? ContainerLevelAccess.NULL
                : ContainerLevelAccess.create(playerInv.player.level(), pos);
        addPlayerInventory(playerInv);
        if (playerInv.player instanceof ServerPlayer serverPlayer) {
            StorageNetwork network = NetworkLookup.get(serverPlayer.server, networkId);
            if (network != null) {
                ServerPayloadHandler.sync(serverPlayer, network, this.view);
            }
        }
    }

    public BlockPos pos() {
        return this.pos;
    }

    public UUID networkId() {
        return this.networkId;
    }

    public ServerPayloadHandler.ViewState view() {
        return this.view;
    }

    private void addPlayerInventory(Inventory playerInv) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 140 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, 8 + col * 18, 198));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack original = slot.getItem().copy();
        if (player instanceof ServerPlayer serverPlayer) {
            // Shift クリックはサーバー側の収納処理へ回す
            ServerPayloadHandler.insertFromMenu(serverPlayer, this.networkId, this.pos, index);
            StorageNetwork network = NetworkLookup.get(serverPlayer.server, this.networkId);
            if (network != null) {
                ServerPayloadHandler.sync(serverPlayer, network, this.view);
            }
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        if (player.level().isClientSide) {
            return true;
        }
        boolean near = AbstractContainerMenu.stillValid(this.access, player, ModBlocks.STORAGE_TERMINAL.get())
                || AbstractContainerMenu.stillValid(this.access, player, ModBlocks.CRAFTING_TERMINAL.get());
        if (!near || !(player instanceof ServerPlayer serverPlayer)) {
            return near;
        }
        StorageNetwork network = NetworkLookup.get(serverPlayer.server, this.networkId);
        return network != null && network.canAccess(player.getUUID());
    }
}
