package com.coffin299.unifiedstorage.block;

import com.coffin299.unifiedstorage.blockentity.CraftingTerminalBlockEntity;
import com.coffin299.unifiedstorage.menu.CraftingTerminalMenu;
import com.coffin299.unifiedstorage.network.NetworkLookup;
import com.coffin299.unifiedstorage.network.StorageNetwork;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * クラフト専用ターミナル。
 */
public class CraftingTerminalBlock extends BaseEntityBlock {
    public static final MapCodec<CraftingTerminalBlock> CODEC = simpleCodec(CraftingTerminalBlock::new);

    public CraftingTerminalBlock(Properties properties) {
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
        return new CraftingTerminalBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
            StorageNetwork network = NetworkLookup.findByTerminal(serverLevel.getServer(), serverLevel.dimension().location(), pos);
            if (network == null) {
                player.displayClientMessage(Component.translatable("message.unifiedstorage.terminal.unlinked"), true);
                return InteractionResult.FAIL;
            }
            if (!network.canAccess(player.getUUID())) {
                player.displayClientMessage(Component.translatable("message.unifiedstorage.denied"), true);
                return InteractionResult.FAIL;
            }
            serverPlayer.openMenu(
                    new SimpleMenuProvider(
                            (id, inv, p) -> new CraftingTerminalMenu(id, inv, pos, network.id()),
                            Component.translatable("block.unifiedstorage.crafting_terminal")
                    ),
                    buf -> {
                        buf.writeBlockPos(pos);
                        buf.writeUUID(network.id());
                    }
            );
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
