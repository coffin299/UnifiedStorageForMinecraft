package com.coffin299.unifiedstorage.blockentity;

import com.coffin299.unifiedstorage.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Bridge の存在マーカー。
 */
public class NetworkBridgeBlockEntity extends BlockEntity {
    public NetworkBridgeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NETWORK_BRIDGE.get(), pos, state);
    }
}
