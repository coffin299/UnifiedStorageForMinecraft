package com.coffin299.unifiedstorage.block;

import com.coffin299.unifiedstorage.blockentity.StorageControllerBlockEntity;
import com.coffin299.unifiedstorage.data.NetworkSavedData;
import com.coffin299.unifiedstorage.network.NetworkGraph;
import com.coffin299.unifiedstorage.network.NetworkLookup;
import com.coffin299.unifiedstorage.network.NetworkOverlayService;
import com.coffin299.unifiedstorage.network.NetworkRuntime;
import com.coffin299.unifiedstorage.network.StorageNetwork;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.UUID;

/**
 * ネットワーク中核。設置で UUID を発行する。
 */
public class StorageControllerBlock extends BaseEntityBlock {
    public static final MapCodec<StorageControllerBlock> CODEC = simpleCodec(StorageControllerBlock::new);

    public StorageControllerBlock(Properties properties) {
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
        return new StorageControllerBlockEntity(pos, state);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        // GameTest の setBlock でもネットワークを作る
        ensureNetwork(level, pos, null);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        ensureNetwork(level, pos, placer);
    }

    /**
     * Controller 座標にネットワークが無ければ生成する。
     */
    private static void ensureNetwork(Level level, BlockPos pos, @Nullable LivingEntity placer) {
        if (level.isClientSide || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        StorageNetwork existing = NetworkLookup.findByController(serverLevel.getServer(), serverLevel.dimension().location(), pos);
        if (existing != null) {
            if (level.getBlockEntity(pos) instanceof StorageControllerBlockEntity be) {
                be.setNetworkId(existing.id());
            }
            return;
        }
        UUID owner = placer != null ? placer.getUUID() : UUID.fromString("00000000-0000-0000-0000-000000000001");
        StorageNetwork network = new StorageNetwork(UUID.randomUUID(), serverLevel.dimension().location(), pos, owner);
        if (placer != null) {
            network.setName(placer.getName().getString() + "'s Network");
        }
        NetworkSavedData.get(serverLevel.getServer()).put(network);
        NetworkOverlayService.syncDimension(serverLevel);
        if (level.getBlockEntity(pos) instanceof StorageControllerBlockEntity be) {
            be.setNetworkId(network.id());
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel) {
            StorageNetwork network = NetworkLookup.findByController(serverLevel.getServer(), serverLevel.dimension().location(), pos);
            if (network != null) {
                NetworkSavedData data = NetworkSavedData.get(serverLevel.getServer());
                for (UUID other : new ArrayList<>(network.connections())) {
                    NetworkGraph.disconnect(data, network.id(), other);
                }
                data.remove(network.id());
                NetworkRuntime.cache().markDirty(network.id());
                NetworkOverlayService.syncDimension(serverLevel);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
