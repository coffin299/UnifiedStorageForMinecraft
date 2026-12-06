package com.coffin299.unifiedstorage.network;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/**
 * Terminal / Interface / Bridge の登録位置。
 */
public final class DeviceRecord {
    private final ResourceLocation dimension;
    private final BlockPos pos;

    public DeviceRecord(ResourceLocation dimension, BlockPos pos) {
        this.dimension = dimension;
        this.pos = pos.immutable();
    }

    public ResourceLocation dimension() {
        return this.dimension;
    }

    public BlockPos pos() {
        return this.pos;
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
        return tag;
    }

    public static DeviceRecord load(CompoundTag tag) {
        return new DeviceRecord(
                ResourceLocation.parse(tag.getString("dimension")),
                new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"))
        );
    }
}
