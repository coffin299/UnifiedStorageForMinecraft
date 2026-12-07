package com.coffin299.unifiedstorage.menu;

import com.coffin299.unifiedstorage.block.UnifiedChestMusicBlock;
import com.coffin299.unifiedstorage.registry.ModBlocks;
import com.coffin299.unifiedstorage.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;

/**
 * Unified Chest Music の Menu。インベントリスロットは持たない。
 */
public class UnifiedChestMusicMenu extends AbstractContainerMenu {
    private final BlockPos pos;
    private final ContainerLevelAccess access;

    public UnifiedChestMusicMenu(int containerId, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInv, buf.readBlockPos());
    }

    public UnifiedChestMusicMenu(int containerId, Inventory playerInv, BlockPos pos) {
        super(ModMenus.UNIFIED_CHEST_MUSIC.get(), containerId);
        this.pos = pos;
        this.access = playerInv.player.level().isClientSide
                ? ContainerLevelAccess.NULL
                : ContainerLevelAccess.create(playerInv.player.level(), pos);
    }

    public BlockPos pos() {
        return this.pos;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.access.execute((level, blockPos) -> UnifiedChestMusicBlock.setActive(level, blockPos, false));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, ModBlocks.UNIFIED_CHEST_MUSIC.get());
    }
}
