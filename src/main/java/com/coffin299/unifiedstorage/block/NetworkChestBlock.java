package com.coffin299.unifiedstorage.block;

import com.coffin299.unifiedstorage.blockentity.NetworkChestBlockEntity;
import com.coffin299.unifiedstorage.menu.NetworkExportMenu;
import com.coffin299.unifiedstorage.network.NetworkLookup;
import com.coffin299.unifiedstorage.network.StorageNetwork;
import com.coffin299.unifiedstorage.registry.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class NetworkChestBlock extends BaseEntityBlock {
    public static final MapCodec<NetworkChestBlock> CODEC = simpleCodec(NetworkChestBlock::new);
    public NetworkChestBlock(Properties properties) { super(properties); }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Nullable @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new NetworkChestBlockEntity(pos, state); }
    @Nullable @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || !state.is(ModBlocks.NETWORK_EXPORT_CHEST.get())) return null;
        return (lvl, pos, st, be) -> { if (be instanceof NetworkChestBlockEntity chest) chest.serverTick(); };
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && state.is(ModBlocks.NETWORK_EXPORT_CHEST.get()) && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
            StorageNetwork network = NetworkLookup.findByInterface(sl.getServer(), sl.dimension().location(), pos);
            if (network == null || !network.canAccess(player.getUUID())) {
                player.displayClientMessage(Component.translatable("message.unifiedstorage.terminal.unlinked"), true);
                return InteractionResult.FAIL;
            }
            sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new NetworkExportMenu(id, inv, pos, network.id()), Component.translatable("block.unifiedstorage.network_export_chest")), buf -> { buf.writeBlockPos(pos); buf.writeUUID(network.id()); });
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel sl) {
            if (sl.getBlockEntity(pos) instanceof NetworkChestBlockEntity chest && chest.exporting()) {
                for (int slot = 0; slot < 5; slot++) {
                    net.minecraft.world.level.block.Block.popResource(level, pos, chest.filters().getStackInSlot(slot).copy());
                    net.minecraft.world.level.block.Block.popResource(level, pos, chest.output().getStackInSlot(slot).copy());
                }
            }
            StorageNetwork network = NetworkLookup.findByInterface(sl.getServer(), sl.dimension().location(), pos);
            if (network != null) {
                network.interfaces().remove(sl.dimension().location() + "@" + pos.getX() + "," + pos.getY() + "," + pos.getZ());
                com.coffin299.unifiedstorage.data.NetworkSavedData.get(sl.getServer()).markDirty();
                com.coffin299.unifiedstorage.network.NetworkOverlayService.syncDimension(sl);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
