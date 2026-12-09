package com.coffin299.unifiedstorage.menu;

import com.coffin299.unifiedstorage.blockentity.NetworkChestBlockEntity;
import com.coffin299.unifiedstorage.network.NetworkLookup;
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

public class NetworkExportMenu extends AbstractContainerMenu {
    private final BlockPos pos;
    private final UUID networkId;
    private final ContainerLevelAccess access;
    public final NetworkChestBlockEntity blockEntity;
    public NetworkExportMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) { this(id, inventory, buf.readBlockPos(), buf.readUUID()); }
    public NetworkExportMenu(int id, Inventory inventory, BlockPos pos, UUID networkId) {
        super(ModMenus.NETWORK_EXPORT_CHEST.get(), id);
        this.pos = pos; this.networkId = networkId;
        this.access = inventory.player.level().isClientSide ? ContainerLevelAccess.NULL : ContainerLevelAccess.create(inventory.player.level(), pos);
        this.blockEntity = inventory.player.level().getBlockEntity(pos) instanceof NetworkChestBlockEntity be ? be : null;
        ItemStackHandler filters = blockEntity == null ? new ItemStackHandler(5) : blockEntity.filters();
        for (int i = 0; i < 5; i++) this.addSlot(new SlotItemHandler(filters, i, 35 + i * 22, 31));
        for (int row=0; row<3; row++) for (int col=0; col<9; col++) this.addSlot(new Slot(inventory, col+row*9+9, 8+col*18, 84+row*18));
        for (int col=0; col<9; col++) this.addSlot(new Slot(inventory,col,8+col*18,142));
    }
    public BlockPos pos() { return pos; }
    public UUID networkId() { return networkId; }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot=this.slots.get(index); if (slot==null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack old=slot.getItem().copy();
        if(index<5) { if(!moveItemStackTo(slot.getItem(),5,41,true)) return ItemStack.EMPTY; }
        else { if(!moveItemStackTo(slot.getItem(),0,5,false)) return ItemStack.EMPTY; }
        if(slot.getItem().isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged(); return old;
    }
    @Override public boolean stillValid(Player player) {
        if(player.level().isClientSide) return true;
        boolean near=AbstractContainerMenu.stillValid(access,player,ModBlocks.NETWORK_EXPORT_CHEST.get());
        if(!near || !(player instanceof ServerPlayer sp)) return near;
        var network=NetworkLookup.get(sp.server,networkId);
        return network!=null && network.canAccess(player.getUUID());
    }
}
