package com.coffin299.unifiedstorage.block;

import com.coffin299.unifiedstorage.blockentity.StorageControllerBlockEntity;
import com.coffin299.unifiedstorage.data.NetworkSavedData;
import com.coffin299.unifiedstorage.menu.StorageTerminalMenu;
import com.coffin299.unifiedstorage.network.NetworkGraph;
import com.coffin299.unifiedstorage.network.NetworkLookup;
import com.coffin299.unifiedstorage.network.NetworkOverlayService;
import com.coffin299.unifiedstorage.network.NetworkRuntime;
import com.coffin299.unifiedstorage.network.StorageNetwork;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.UUID;

/**
 * ネットワーク中核。設置で UUID を発行し、統合 GUI を開く。
 */
public class StorageControllerBlock extends BaseEntityBlock {
    public static final MapCodec<StorageControllerBlock> CODEC = simpleCodec(StorageControllerBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public StorageControllerBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // プレイヤーの向きと逆を正面にする
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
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
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
            StorageNetwork network = NetworkLookup.findByController(
                    serverLevel.getServer(),
                    serverLevel.dimension().location(),
                    pos
            );
            if (network == null) {
                player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.missing_network"), true);
                return InteractionResult.FAIL;
            }
            if (!network.canAccess(player.getUUID())) {
                player.displayClientMessage(Component.translatable("message.unifiedstorage.denied"), true);
                return InteractionResult.FAIL;
            }
            serverPlayer.openMenu(
                    new SimpleMenuProvider(
                            (id, inv, p) -> new StorageTerminalMenu(id, inv, pos, network.id()),
                            Component.translatable("block.unifiedstorage.storage_controller")
                    ),
                    buf -> {
                        buf.writeBlockPos(pos);
                        buf.writeUUID(network.id());
                    }
            );
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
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
            network.setName(uniqueDefaultName(serverLevel.getServer(), placer.getName().getString() + "のネットワーク"));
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
                StorageNetwork mergedInto = data.all().stream()
                        .filter(candidate -> !candidate.id().equals(network.id()) && NetworkGraph.sameIdentity(network, candidate))
                        .findFirst().orElse(null);
                if (mergedInto != null) {
                    NetworkGraph.absorb(data, mergedInto, network);
                    NetworkRuntime.cache().markAllDirty();
                    NetworkOverlayService.syncAll(serverLevel.getServer());
                    super.onRemove(state, level, pos, newState, movedByPiston);
                    return;
                }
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

    /**
     * 既存ネットワークと重ならない初期名を作る。
     */
    private static String uniqueDefaultName(net.minecraft.server.MinecraftServer server, String base) {
        String candidate = base;
        int suffix = 2;
        while (nameUsed(server, candidate)) {
            candidate = base + " " + suffix;
            suffix++;
        }
        return candidate;
    }

    private static boolean nameUsed(net.minecraft.server.MinecraftServer server, String name) {
        for (StorageNetwork network : NetworkSavedData.get(server).all()) {
            if (network.name().equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }
}
