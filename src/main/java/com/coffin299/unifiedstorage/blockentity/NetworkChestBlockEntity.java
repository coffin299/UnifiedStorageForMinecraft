package com.coffin299.unifiedstorage.blockentity;

import com.coffin299.unifiedstorage.automation.NetworkExportItemHandler;
import com.coffin299.unifiedstorage.automation.NetworkImportItemHandler;
import com.coffin299.unifiedstorage.network.NetworkLookup;
import com.coffin299.unifiedstorage.network.NetworkRuntime;
import com.coffin299.unifiedstorage.registry.ModBlockEntities;
import com.coffin299.unifiedstorage.registry.ModBlocks;
import com.coffin299.unifiedstorage.storage.ItemStackKey;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Shared entity for the network import and filtered export chests. */
public class NetworkChestBlockEntity extends BlockEntity {
    private final boolean exporting;
    private final ItemStackHandler filters = new ItemStackHandler(5) {
        @Override protected void onContentsChanged(int slot) { NetworkChestBlockEntity.this.setChanged(); }
        @Override public int getSlotLimit(int slot) { return 1; }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return NetworkChestBlockEntity.this.exporting && !stack.isEmpty(); }
    };
    private final ItemStackHandler output = new ItemStackHandler(5) {
        @Override protected void onContentsChanged(int slot) { NetworkChestBlockEntity.this.setChanged(); }
    };
    private final IItemHandler importHandler = new NetworkImportItemHandler(this);
    private final IItemHandler exportHandler = new NetworkExportItemHandler(this);
    private int cooldown;

    public NetworkChestBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NETWORK_CHEST.get(), pos, state);
        this.exporting = state.is(ModBlocks.NETWORK_EXPORT_CHEST.get());
    }
    public boolean exporting() { return this.exporting; }
    public ItemStackHandler filters() { return this.filters; }
    public ItemStackHandler output() { return this.output; }
    public IItemHandler itemHandler() { return this.exporting ? this.exportHandler : this.importHandler; }

    public void serverTick() {
        if (!this.exporting || !(this.level instanceof ServerLevel level)) return;
        if (this.cooldown-- > 0) return;
        this.cooldown = 10;
        var network = NetworkLookup.findByInterface(level.getServer(), level.dimension().location(), this.worldPosition);
        if (network == null) return;
        for (int slot = 0; slot < 5; slot++) {
            ItemStack target = this.filters.getStackInSlot(slot);
            if (target.isEmpty() || !this.output.getStackInSlot(slot).isEmpty()) continue;
            ItemStack pulled = NetworkRuntime.transfer().extract(level.getServer(), network.id(), ItemStackKey.of(target), 64);
            if (!pulled.isEmpty()) this.output.setStackInSlot(slot, pulled);
        }
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("filters")) this.filters.deserializeNBT(registries, tag.getCompound("filters"));
        if (tag.contains("output")) this.output.deserializeNBT(registries, tag.getCompound("output"));
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("filters", this.filters.serializeNBT(registries));
        tag.put("output", this.output.serializeNBT(registries));
    }
}
