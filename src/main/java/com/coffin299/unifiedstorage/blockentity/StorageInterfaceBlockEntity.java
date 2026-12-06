package com.coffin299.unifiedstorage.blockentity;

import com.coffin299.unifiedstorage.automation.InterfaceItemHandler;
import com.coffin299.unifiedstorage.automation.InterfaceMode;
import com.coffin299.unifiedstorage.automation.RedstoneMode;
import com.coffin299.unifiedstorage.filter.StorageFilter;
import com.coffin299.unifiedstorage.network.NetworkLookup;
import com.coffin299.unifiedstorage.network.NetworkRuntime;
import com.coffin299.unifiedstorage.network.StorageNetwork;
import com.coffin299.unifiedstorage.registry.ModBlockEntities;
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

/**
 * Interface の設定とバッファ。毎 tick 全ストレージは走査しない。
 */
public class StorageInterfaceBlockEntity extends BlockEntity {
    private final ItemStackHandler buffer = new ItemStackHandler(9) {
        @Override
        protected void onContentsChanged(int slot) {
            StorageInterfaceBlockEntity.this.setChanged();
        }
    };
    private final InterfaceItemHandler handler = new InterfaceItemHandler(this, this.buffer);
    private StorageFilter insertFilter = new StorageFilter();
    private StorageFilter extractFilter = new StorageFilter();
    private RedstoneMode redstoneMode = RedstoneMode.ALWAYS;
    private InterfaceMode mode = InterfaceMode.BOTH;
    private int extractAmount = 8;
    private int speed = 8;
    private int priority = 0;
    private int cooldown = 0;
    private ItemStack extractTarget = ItemStack.EMPTY;

    public StorageInterfaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STORAGE_INTERFACE.get(), pos, state);
    }

    public IItemHandler getItemHandler() {
        return this.handler;
    }

    public ItemStackHandler buffer() {
        return this.buffer;
    }

    public StorageFilter insertFilter() {
        return this.insertFilter;
    }

    public StorageFilter extractFilter() {
        return this.extractFilter;
    }

    public RedstoneMode redstoneMode() {
        return this.redstoneMode;
    }

    public void setRedstoneMode(RedstoneMode redstoneMode) {
        this.redstoneMode = redstoneMode;
        this.setChanged();
    }

    public InterfaceMode mode() {
        return this.mode;
    }

    public void setMode(InterfaceMode mode) {
        this.mode = mode;
        this.setChanged();
    }

    public int extractAmount() {
        return this.extractAmount;
    }

    public void setExtractAmount(int extractAmount) {
        this.extractAmount = Math.max(1, Math.min(64, extractAmount));
        this.setChanged();
    }

    public int speed() {
        return this.speed;
    }

    public void setSpeed(int speed) {
        this.speed = Math.max(1, Math.min(64, speed));
        this.setChanged();
    }

    public int priority() {
        return this.priority;
    }

    public void setPriority(int priority) {
        this.priority = priority;
        this.setChanged();
    }

    public ItemStack extractTarget() {
        return this.extractTarget;
    }

    public void setExtractTarget(ItemStack extractTarget) {
        this.extractTarget = extractTarget.copy();
        this.setChanged();
    }

    public boolean isActive() {
        if (this.level == null) {
            return false;
        }
        boolean powered = this.level.hasNeighborSignal(this.worldPosition);
        return this.redstoneMode.allows(powered);
    }

    public boolean canImport() {
        return this.isActive() && (this.mode == InterfaceMode.IMPORT || this.mode == InterfaceMode.BOTH);
    }

    public boolean canExport() {
        return this.isActive() && (this.mode == InterfaceMode.EXPORT || this.mode == InterfaceMode.BOTH);
    }

    public boolean matchesInsertFilter(ItemStack stack) {
        return this.insertFilter.allowsInsert(stack, 0);
    }

    public boolean matchesExtractFilter(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (!this.extractTarget.isEmpty() && !ItemStack.isSameItemSameComponents(this.extractTarget, stack)) {
            return false;
        }
        return this.extractFilter.allowsExtract(stack, stack.getCount()) || this.extractFilter.isEmpty();
    }

    public void serverTick() {
        if (!(this.level instanceof ServerLevel serverLevel) || !this.isActive()) {
            return;
        }
        if (this.cooldown > 0) {
            this.cooldown--;
            return;
        }
        this.cooldown = Math.max(1, 20 / Math.max(1, this.speed / 4));
        StorageNetwork network = NetworkLookup.findByInterface(
                serverLevel.getServer(),
                serverLevel.dimension().location(),
                this.worldPosition
        );
        if (network == null) {
            return;
        }
        if (this.canImport()) {
            this.pushBuffer(serverLevel, network);
        }
        if (this.canExport()) {
            this.pullToBuffer(serverLevel, network);
        }
    }

    private void pushBuffer(ServerLevel level, StorageNetwork network) {
        for (int slot = 0; slot < this.buffer.getSlots(); slot++) {
            ItemStack stack = this.buffer.getStackInSlot(slot);
            if (stack.isEmpty() || !this.matchesInsertFilter(stack)) {
                continue;
            }
            ItemStack leftover = NetworkRuntime.transfer().insert(level.getServer(), network.id(), stack.copy());
            int moved = stack.getCount() - leftover.getCount();
            if (moved > 0) {
                this.buffer.extractItem(slot, moved, false);
            }
        }
    }

    private void pullToBuffer(ServerLevel level, StorageNetwork network) {
        ItemStackKey key = null;
        if (!this.extractTarget.isEmpty()) {
            key = ItemStackKey.of(this.extractTarget);
        } else {
            // フィルターのみの場合はネットワーク先頭の一致品を探す。キャッシュではなく転送サービスで試す
            var snapshot = NetworkRuntime.cache().getOrRebuild(level.getServer(), network.id(), false);
            for (var entry : snapshot.entries) {
                if (this.matchesExtractFilter(entry.key().prototype())) {
                    key = entry.key();
                    break;
                }
            }
        }
        if (key == null) {
            return;
        }
        ItemStack extracted = NetworkRuntime.transfer().extract(level.getServer(), network.id(), key, this.extractAmount);
        if (extracted.isEmpty()) {
            return;
        }
        ItemStack leftover = extracted;
        for (int slot = 0; slot < this.buffer.getSlots() && !leftover.isEmpty(); slot++) {
            leftover = this.buffer.insertItem(slot, leftover, false);
        }
        if (!leftover.isEmpty()) {
            // 戻せなければプレイヤーへ落とさずネットワークへ戻し、消失を防ぐ
            NetworkRuntime.transfer().insert(level.getServer(), network.id(), leftover);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.buffer.deserializeNBT(registries, tag.getCompound("buffer"));
        if (tag.contains("insertFilter")) {
            this.insertFilter = StorageFilter.load(tag.getCompound("insertFilter"));
        }
        if (tag.contains("extractFilter")) {
            this.extractFilter = StorageFilter.load(tag.getCompound("extractFilter"));
        }
        if (tag.contains("redstone")) {
            this.redstoneMode = RedstoneMode.valueOf(tag.getString("redstone"));
        }
        if (tag.contains("mode")) {
            this.mode = InterfaceMode.valueOf(tag.getString("mode"));
        }
        this.extractAmount = tag.contains("extractAmount") ? tag.getInt("extractAmount") : 8;
        this.speed = tag.contains("speed") ? tag.getInt("speed") : 8;
        this.priority = tag.getInt("priority");
        if (tag.contains("extractTarget")) {
            this.extractTarget = ItemStack.parseOptional(registries, tag.getCompound("extractTarget"));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("buffer", this.buffer.serializeNBT(registries));
        tag.put("insertFilter", this.insertFilter.save());
        tag.put("extractFilter", this.extractFilter.save());
        tag.putString("redstone", this.redstoneMode.name());
        tag.putString("mode", this.mode.name());
        tag.putInt("extractAmount", this.extractAmount);
        tag.putInt("speed", this.speed);
        tag.putInt("priority", this.priority);
        if (!this.extractTarget.isEmpty()) {
            tag.put("extractTarget", this.extractTarget.save(registries));
        }
    }
}
