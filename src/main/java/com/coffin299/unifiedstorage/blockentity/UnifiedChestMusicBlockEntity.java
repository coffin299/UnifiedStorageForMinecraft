package com.coffin299.unifiedstorage.blockentity;

import com.coffin299.unifiedstorage.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Unified Chest Music の BlockEntity。音楽データ本体は持たない。
 */
public class UnifiedChestMusicBlockEntity extends BlockEntity {
    public UnifiedChestMusicBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.UNIFIED_CHEST_MUSIC.get(), pos, state);
    }
}
