package com.coffin299.unifiedstorage.block;

import com.coffin299.unifiedstorage.blockentity.NetworkBridgeBlockEntity;
import com.coffin299.unifiedstorage.data.NetworkSavedData;
import com.coffin299.unifiedstorage.network.NetworkGraph;
import com.coffin299.unifiedstorage.network.NetworkLookup;
import com.coffin299.unifiedstorage.network.StorageNetwork;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.UUID;

/**
 * ネットワーク間接続ブロック。Linker で2ネットワークを結ぶ。
 */
public class NetworkBridgeBlock extends BaseEntityBlock {
    public static final MapCodec<NetworkBridgeBlock> CODEC = simpleCodec(NetworkBridgeBlock::new);

    public NetworkBridgeBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NetworkBridgeBlockEntity(pos, state);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel) {
            StorageNetwork network = NetworkLookup.findByBridge(serverLevel.getServer(), serverLevel.dimension().location(), pos);
            if (network != null) {
                network.bridges().remove(serverLevel.dimension().location() + "@" + pos.getX() + "," + pos.getY() + "," + pos.getZ());
                // この Bridge だけが接続根拠なら切断は GUI / Linker 側でも行う。破壊時は接続を維持せず外す
                for (UUID other : new ArrayList<>(network.connections())) {
                    NetworkGraph.disconnect(NetworkSavedData.get(serverLevel.getServer()), network.id(), other);
                }
                NetworkSavedData.get(serverLevel.getServer()).markDirty();
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
