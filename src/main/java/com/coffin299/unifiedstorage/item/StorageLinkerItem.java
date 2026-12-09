package com.coffin299.unifiedstorage.item;

import com.coffin299.unifiedstorage.block.StorageControllerBlock;
import com.coffin299.unifiedstorage.data.NetworkSavedData;
import com.coffin299.unifiedstorage.filter.StorageFilter;
import com.coffin299.unifiedstorage.network.NetworkGraph;
import com.coffin299.unifiedstorage.network.NetworkLookup;
import com.coffin299.unifiedstorage.network.NetworkOverlayService;
import com.coffin299.unifiedstorage.network.NetworkRuntime;
import com.coffin299.unifiedstorage.network.StorageNetwork;
import com.coffin299.unifiedstorage.network.StorageRecord;
import com.coffin299.unifiedstorage.registry.ModDataComponents;
import com.coffin299.unifiedstorage.storage.DoubleChestNormalizer;
import com.coffin299.unifiedstorage.storage.StorageAdapterFactory;
import com.coffin299.unifiedstorage.storage.StorageLinkService;
import com.coffin299.unifiedstorage.storage.StorageNameService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * ネットワーク選択とストレージ登録を行う Linker。
 */
public class StorageLinkerItem extends Item {
    public StorageLinkerItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        // 選択状態を先に出し、続けて操作手順を並べる
        LinkerData data = stack.getOrDefault(ModDataComponents.LINKER_DATA.get(), LinkerData.EMPTY);
        if (data.selected() && data.networkId().isPresent()) {
            tooltip.add(Component.translatable("tooltip.unifiedstorage.linker.selected").withStyle(ChatFormatting.GREEN));
        } else {
            tooltip.add(Component.translatable("tooltip.unifiedstorage.linker.unselected").withStyle(ChatFormatting.YELLOW));
        }
        tooltip.add(Component.translatable("tooltip.unifiedstorage.linker.use_controller").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.unifiedstorage.linker.use_storage").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.unifiedstorage.linker.use_unlink").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.unifiedstorage.linker.use_bridge").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.unifiedstorage.linker.use_dimension").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.unifiedstorage.linker.look").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (context.getLevel().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        ServerLevel level = (ServerLevel) context.getLevel();
        ItemStack stack = context.getItemInHand();
        BlockPos pos = context.getClickedPos();
        Block block = level.getBlockState(pos).getBlock();
        LinkerData data = stack.getOrDefault(ModDataComponents.LINKER_DATA.get(), LinkerData.EMPTY);
        ResourceLocation dimension = level.dimension().location();
        Direction face = context.getClickedFace();

        if (block instanceof StorageControllerBlock) {
            return handleController(player, stack, data, level, pos, dimension);
        }
        if (!data.selected() || data.networkId().isEmpty()) {
            player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.need_network"), true);
            return InteractionResult.FAIL;
        }
        StorageNetwork network = NetworkLookup.get(level.getServer(), data.networkId().get());
        if (network == null) {
            player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.missing_network"), true);
            return InteractionResult.FAIL;
        }
        if (!network.canAccess(player.getUUID())) {
            player.displayClientMessage(Component.translatable("message.unifiedstorage.denied"), true);
            return InteractionResult.FAIL;
        }
        if (data.dimension().isPresent() && !data.dimension().get().equals(dimension)) {
            player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.wrong_dimension"), true);
            return InteractionResult.FAIL;
        }
        if (block instanceof com.coffin299.unifiedstorage.block.NetworkChestBlock) {
            com.coffin299.unifiedstorage.network.DeviceRecord device = new com.coffin299.unifiedstorage.network.DeviceRecord(dimension, pos);
            StorageNetwork existingDevice = NetworkLookup.findByInterface(level.getServer(), dimension, pos);
            if (existingDevice != null && !existingDevice.id().equals(network.id())) {
                player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.device_already_linked"), true);
                return InteractionResult.FAIL;
            }
            if (player.isShiftKeyDown()) {
                if (network.interfaces().remove(device.identityKey()) == null) {
                    player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.not_storage"), true);
                    return InteractionResult.FAIL;
                }
            } else {
                network.interfaces().put(device.identityKey(), device);
            }
            com.coffin299.unifiedstorage.data.NetworkSavedData.get(level.getServer()).markDirty();
            NetworkOverlayService.syncDimension(level);
            player.displayClientMessage(Component.translatable(
                    player.isShiftKeyDown() ? "message.unifiedstorage.linker.unlinked" : "message.unifiedstorage.linker.linked",
                    block.getName()
            ), true);
            return InteractionResult.CONSUME;
        }
        return toggleStorage(player, network, level, dimension, pos, face, player.isShiftKeyDown());
    }

    /**
     * 右クリックは Controller のネットワークへ切り替える。Shift + 別 Controller は接続を切り替える。
     */
    private InteractionResult handleController(
            Player player,
            ItemStack stack,
            LinkerData data,
            ServerLevel level,
            BlockPos pos,
            ResourceLocation dimension
    ) {
        // クリックした Controller のネットワークを探す
        StorageNetwork target = NetworkLookup.findByController(level.getServer(), dimension, pos);
        if (target == null) {
            // 未作成なら選択も接続もできない
            player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.missing_network"), true);
            return InteractionResult.FAIL;
        }
        if (!target.canAccess(player.getUUID())) {
            // 権限のないネットワークは操作しない
            player.displayClientMessage(Component.translatable("message.unifiedstorage.denied"), true);
            return InteractionResult.FAIL;
        }
        if (data.selected() && data.networkId().isPresent()) {
            StorageNetwork selected = NetworkLookup.get(level.getServer(), data.networkId().get());
            if (selected != null && NetworkGraph.sameIdentity(selected, target)) {
                player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.same_network", target.name()), true);
                return InteractionResult.CONSUME;
            }
        }
        // 未選択、同じ Controller、または Shift なしは選択を切り替える
        if (!player.isShiftKeyDown()
                || !data.selected()
                || data.networkId().isEmpty()
                || data.networkId().get().equals(target.id())) {
            return selectController(player, stack, target, dimension);
        }
        // 接続元として、今選んでいるネットワークを取る
        StorageNetwork selected = NetworkLookup.get(level.getServer(), data.networkId().get());
        if (selected == null) {
            // 消えた選択は対象 Controller の選択へ戻す
            return selectController(player, stack, target, dimension);
        }
        if (!selected.canAccess(player.getUUID())) {
            // 選択中ネットワークの権限が無ければ接続しない
            player.displayClientMessage(Component.translatable("message.unifiedstorage.denied"), true);
            return InteractionResult.FAIL;
        }
        NetworkSavedData saved = NetworkSavedData.get(level.getServer());
        // 既に繋がっていれば Shift で切断する
        if (selected.connections().contains(target.id()) || target.connections().contains(selected.id())) {
            NetworkGraph.disconnect(saved, selected.id(), target.id());
            player.displayClientMessage(Component.translatable("message.unifiedstorage.bridge.disconnected"), true);
            return InteractionResult.CONSUME;
        }
        // 切断されていれば Shift で接続する
        boolean connected = NetworkGraph.connect(saved, selected.id(), target.id());
        if (!connected) {
            // 異ディメンションや循環などで接続できない
            player.displayClientMessage(Component.translatable("message.unifiedstorage.bridge.failed"), true);
            return InteractionResult.FAIL;
        }
        player.displayClientMessage(Component.translatable("message.unifiedstorage.bridge.connected"), true);
        return InteractionResult.CONSUME;
    }

    private InteractionResult selectController(Player player, ItemStack stack, StorageNetwork network, ResourceLocation dimension) {
        LinkerData next = LinkerData.EMPTY.withSelection(network.id(), dimension, network.owner());
        stack.set(ModDataComponents.LINKER_DATA.get(), next);
        player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.selected", network.name()), true);
        return InteractionResult.CONSUME;
    }

    private InteractionResult toggleStorage(
            Player player,
            StorageNetwork network,
            ServerLevel level,
            ResourceLocation dimension,
            BlockPos pos,
            Direction face,
            boolean unlink
    ) {
        if (!level.hasChunkAt(pos)) {
            player.displayClientMessage(Component.translatable("message.unifiedstorage.unloaded"), true);
            return InteractionResult.FAIL;
        }
        BlockPos canonical = DoubleChestNormalizer.canonicalPos(level, pos);
        StorageRecord record = new StorageRecord(dimension, canonical, face, 0, new StorageFilter());
        if (unlink) {
            // 正規座標だけでなく、同じ箱の別登録も外して色を残さない
            boolean removed = StorageLinkService.unlinkCovering(
                    level,
                    network,
                    player.getUUID(),
                    pos
            );
            if (!removed) {
                // 対象ネットワークに登録が無ければ外せていない
                player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.not_storage"), true);
                return InteractionResult.FAIL;
            }
            player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.unlinked", "storage"), true);
            return InteractionResult.CONSUME;
        }
        if (StorageAdapterFactory.create(level, canonical, face) == null) {
            player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.not_storage"), true);
            return InteractionResult.FAIL;
        }
        network.storages().put(record.identityKey(), record);
        // 名前を持てるストレージはネットワーク名にする
        StorageNameService.apply(level, network, record);
        NetworkSavedData.get(level.getServer()).markDirty();
        NetworkRuntime.cache().markDirty(network.id());
        NetworkOverlayService.syncDimension(level);
        player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.linked", "storage"), true);
        return InteractionResult.CONSUME;
    }
}
