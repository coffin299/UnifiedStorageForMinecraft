package com.coffin299.unifiedstorage.item;

import com.coffin299.unifiedstorage.block.CraftingTerminalBlock;
import com.coffin299.unifiedstorage.block.NetworkBridgeBlock;
import com.coffin299.unifiedstorage.block.StorageControllerBlock;
import com.coffin299.unifiedstorage.block.StorageInterfaceBlock;
import com.coffin299.unifiedstorage.block.StorageTerminalBlock;
import com.coffin299.unifiedstorage.data.NetworkSavedData;
import com.coffin299.unifiedstorage.filter.StorageFilter;
import com.coffin299.unifiedstorage.network.DeviceRecord;
import com.coffin299.unifiedstorage.network.NetworkGraph;
import com.coffin299.unifiedstorage.network.NetworkLookup;
import com.coffin299.unifiedstorage.network.NetworkOverlayService;
import com.coffin299.unifiedstorage.network.NetworkRuntime;
import com.coffin299.unifiedstorage.network.StorageNetwork;
import com.coffin299.unifiedstorage.network.StorageRecord;
import com.coffin299.unifiedstorage.registry.ModDataComponents;
import com.coffin299.unifiedstorage.storage.DoubleChestNormalizer;
import com.coffin299.unifiedstorage.storage.StorageAdapterFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

/**
 * ネットワーク選択と登録を行う Linker。
 */
public class StorageLinkerItem extends Item {
    public StorageLinkerItem(Properties properties) {
        super(properties);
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
            return selectController(player, stack, level, pos, dimension);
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

        boolean unlink = player.isShiftKeyDown();
        if (block instanceof StorageTerminalBlock || block instanceof CraftingTerminalBlock) {
            return toggleDevice(player, network, network.terminals(), dimension, pos, unlink, "terminal");
        }
        if (block instanceof StorageInterfaceBlock) {
            return toggleDevice(player, network, network.interfaces(), dimension, pos, unlink, "interface");
        }
        if (block instanceof NetworkBridgeBlock) {
            return handleBridge(player, network, level, dimension, pos, unlink);
        }
        return toggleStorage(player, network, level, dimension, pos, face, unlink);
    }

    private InteractionResult selectController(Player player, ItemStack stack, ServerLevel level, BlockPos pos, ResourceLocation dimension) {
        StorageNetwork network = NetworkLookup.findByController(level.getServer(), dimension, pos);
        if (network == null) {
            player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.missing_network"), true);
            return InteractionResult.FAIL;
        }
        if (!network.canAccess(player.getUUID())) {
            player.displayClientMessage(Component.translatable("message.unifiedstorage.denied"), true);
            return InteractionResult.FAIL;
        }
        LinkerData next = LinkerData.EMPTY.withSelection(network.id(), dimension, network.owner());
        stack.set(ModDataComponents.LINKER_DATA.get(), next);
        player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.selected", network.name()), true);
        return InteractionResult.CONSUME;
    }

    private InteractionResult toggleDevice(
            Player player,
            StorageNetwork network,
            java.util.Map<String, DeviceRecord> registry,
            ResourceLocation dimension,
            BlockPos pos,
            boolean unlink,
            String kind
    ) {
        DeviceRecord record = new DeviceRecord(dimension, pos);
        if (unlink) {
            registry.remove(record.identityKey());
            NetworkSavedData.get(player.getServer()).markDirty();
            player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.unlinked", kind), true);
            return InteractionResult.CONSUME;
        }
        registry.put(record.identityKey(), record);
        NetworkSavedData.get(player.getServer()).markDirty();
        player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.linked", kind), true);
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
            network.storages().remove(record.identityKey());
            NetworkSavedData.get(level.getServer()).markDirty();
            NetworkRuntime.cache().markDirty(network.id());
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                NetworkOverlayService.syncDimension(level);
                NetworkOverlayService.sync(serverPlayer);
            }
            player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.unlinked", "storage"), true);
            return InteractionResult.CONSUME;
        }
        if (StorageAdapterFactory.create(level, canonical, face) == null) {
            player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.not_storage"), true);
            return InteractionResult.FAIL;
        }
        network.storages().put(record.identityKey(), record);
        NetworkSavedData.get(level.getServer()).markDirty();
        NetworkRuntime.cache().markDirty(network.id());
        NetworkOverlayService.syncDimension(level);
        player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.linked", "storage"), true);
        return InteractionResult.CONSUME;
    }

    private InteractionResult handleBridge(
            Player player,
            StorageNetwork selected,
            ServerLevel level,
            ResourceLocation dimension,
            BlockPos pos,
            boolean unlink
    ) {
        DeviceRecord record = new DeviceRecord(dimension, pos);
        if (unlink) {
            selected.bridges().remove(record.identityKey());
            StorageNetwork other = NetworkLookup.findByBridge(level.getServer(), dimension, pos);
            if (other != null && !other.id().equals(selected.id())) {
                NetworkGraph.disconnect(NetworkSavedData.get(level.getServer()), selected.id(), other.id());
            }
            NetworkSavedData.get(level.getServer()).markDirty();
            player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.unlinked", "bridge"), true);
            return InteractionResult.CONSUME;
        }
        StorageNetwork existing = NetworkLookup.findByBridge(level.getServer(), dimension, pos);
        selected.bridges().put(record.identityKey(), record);
        if (existing != null && !existing.id().equals(selected.id())) {
            boolean connected = NetworkGraph.connect(NetworkSavedData.get(level.getServer()), selected.id(), existing.id());
            if (!connected) {
                player.displayClientMessage(Component.translatable("message.unifiedstorage.bridge.failed"), true);
                return InteractionResult.FAIL;
            }
            player.displayClientMessage(Component.translatable("message.unifiedstorage.bridge.connected"), true);
        } else {
            player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.linked", "bridge"), true);
        }
        NetworkSavedData.get(level.getServer()).markDirty();
        return InteractionResult.CONSUME;
    }
}
