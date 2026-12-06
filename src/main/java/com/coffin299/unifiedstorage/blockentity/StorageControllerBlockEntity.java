package com.coffin299.unifiedstorage.blockentity;

import com.coffin299.unifiedstorage.automation.ControllerItemHandler;
import com.coffin299.unifiedstorage.network.NetworkLookup;
import com.coffin299.unifiedstorage.network.StorageNetwork;
import com.coffin299.unifiedstorage.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.UUID;

/**
 * Controller のネットワーク UUID を保持する。
 */
public class StorageControllerBlockEntity extends BlockEntity {
    private UUID networkId;
    // ホッパー搬入用
    private final IItemHandler itemHandler = new ControllerItemHandler(this);

    public StorageControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STORAGE_CONTROLLER.get(), pos, state);
    }

    public IItemHandler getItemHandler() {
        return this.itemHandler;
    }

    public UUID getNetworkId() {
        if (this.networkId == null && this.level instanceof ServerLevel serverLevel) {
            StorageNetwork network = NetworkLookup.findByController(
                    serverLevel.getServer(),
                    serverLevel.dimension().location(),
                    this.worldPosition
            );
            if (network != null) {
                this.networkId = network.id();
            }
        }
        return this.networkId;
    }

    public void setNetworkId(UUID networkId) {
        this.networkId = networkId;
        this.setChanged();
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.hasUUID("networkId")) {
            this.networkId = tag.getUUID("networkId");
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (this.networkId != null) {
            tag.putUUID("networkId", this.networkId);
        }
    }
}
