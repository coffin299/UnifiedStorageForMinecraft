package com.coffin299.unifiedstorage.blockentity;

import com.coffin299.unifiedstorage.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Crafting Terminal の存在マーカー。
 */
public class CraftingTerminalBlockEntity extends BlockEntity {
    public CraftingTerminalBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CRAFTING_TERMINAL.get(), pos, state);
    }
}
