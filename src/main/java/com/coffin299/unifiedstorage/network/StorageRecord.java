package com.coffin299.unifiedstorage.network;

import com.coffin299.unifiedstorage.filter.StorageFilter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Storage Registry の1件。アイテム実体は持たない。
 */
public final class StorageRecord {
    private final ResourceLocation dimension;
    private final BlockPos pos;
    @Nullable
    private Direction side;
    private int priority;
    private final StorageFilter filter;

    public StorageRecord(ResourceLocation dimension, BlockPos pos, @Nullable Direction side, int priority, StorageFilter filter) {
        this.dimension = dimension;
        this.pos = pos.immutable();
        this.side = side;
        this.priority = priority;
        this.filter = filter;
    }

    public ResourceLocation dimension() {
        return this.dimension;
    }

    public BlockPos pos() {
        return this.pos;
    }

    @Nullable
    public Direction side() {
        return this.side;
    }

    public void setSide(@Nullable Direction side) {
        this.side = side;
    }

    public int priority() {
        return this.priority;
    }

    public void setPriority(int priority) {
        this.priority = priority;
    }

    public StorageFilter filter() {
        return this.filter;
    }

    public String identityKey() {
        return this.dimension + "@" + this.pos.getX() + "," + this.pos.getY() + "," + this.pos.getZ();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("dimension", this.dimension.toString());
        tag.putInt("x", this.pos.getX());
        tag.putInt("y", this.pos.getY());
        tag.putInt("z", this.pos.getZ());
        if (this.side != null) {
            tag.putString("side", this.side.getName());
        }
        tag.putInt("priority", this.priority);
        tag.put("filter", this.filter.save());
        return tag;
    }

    public static StorageRecord load(CompoundTag tag) {
        ResourceLocation dimension = ResourceLocation.parse(tag.getString("dimension"));
        BlockPos pos = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
        Direction side = tag.contains("side") ? Direction.byName(tag.getString("side")) : null;
        int priority = tag.getInt("priority");
        StorageFilter filter = tag.contains("filter") ? StorageFilter.load(tag.getCompound("filter")) : new StorageFilter();
        return new StorageRecord(dimension, pos, side, priority, filter);
    }
}
