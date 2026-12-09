package com.coffin299.unifiedstorage.item;

import com.coffin299.unifiedstorage.menu.StorageTerminalMenu;
import com.coffin299.unifiedstorage.network.NetworkLookup;
import com.coffin299.unifiedstorage.network.StorageNetwork;
import com.coffin299.unifiedstorage.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

import java.util.UUID;
import java.util.List;

/** Opens a network terminal remotely after being bound to a controller. */
public class PortableTerminalItem extends Item {
    public PortableTerminalItem(Properties properties) { super(properties.stacksTo(1)); }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        UUID id = stack.get(ModDataComponents.PORTABLE_NETWORK.get());
        tooltip.add(Component.translatable(id == null ? "tooltip.unifiedstorage.portable_terminal.unlinked" : "tooltip.unifiedstorage.portable_terminal.linked").withStyle(id == null ? net.minecraft.ChatFormatting.YELLOW : net.minecraft.ChatFormatting.GREEN));
        tooltip.add(Component.translatable("tooltip.unifiedstorage.portable_terminal"));
    }

    @Override
    public net.minecraft.world.InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level) || context.getPlayer() == null) return net.minecraft.world.InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(context.getClickedPos()) instanceof com.coffin299.unifiedstorage.blockentity.StorageControllerBlockEntity)) return net.minecraft.world.InteractionResult.PASS;
        StorageNetwork network = NetworkLookup.findByController(level.getServer(), level.dimension().location(), context.getClickedPos());
        if (network == null || !network.canAccess(context.getPlayer().getUUID())) return net.minecraft.world.InteractionResult.FAIL;
        context.getItemInHand().set(ModDataComponents.PORTABLE_NETWORK.get(), network.id());
        context.getPlayer().displayClientMessage(Component.translatable("message.unifiedstorage.portable.linked", network.name()), true);
        return net.minecraft.world.InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        UUID id = stack.get(ModDataComponents.PORTABLE_NETWORK.get());
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        StorageNetwork network = id == null ? null : NetworkLookup.get(serverLevel.getServer(), id);
        if (network == null || !network.canAccess(player.getUUID())) {
            player.displayClientMessage(Component.translatable("message.unifiedstorage.portable.unlinked"), true);
            return InteractionResultHolder.fail(stack);
        }
        BlockPos anchor = player.blockPosition();
        serverPlayer.openMenu(new SimpleMenuProvider(
                (menuId, inv, p) -> new StorageTerminalMenu(menuId, inv, anchor, network.id()),
                Component.translatable("item.unifiedstorage.portable_terminal")
        ), buf -> { buf.writeBlockPos(anchor); buf.writeUUID(network.id()); });
        return InteractionResultHolder.consume(stack);
    }
}
