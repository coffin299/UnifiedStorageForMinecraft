package com.coffin299.unifiedstorage.blockentity;

import com.coffin299.unifiedstorage.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Terminal の存在マーカー。ネットワーク所属は SavedData 側。
 */
public class StorageTerminalBlockEntity extends BlockEntity {
    public StorageTerminalBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STORAGE_TERMINAL.get(), pos, state);
    }
}
