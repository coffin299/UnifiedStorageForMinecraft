package com.coffin299.unifiedstorage.registry;

import com.coffin299.unifiedstorage.UnifiedStorage;
import com.coffin299.unifiedstorage.item.NetworkMusicDiscItem;
import com.coffin299.unifiedstorage.item.StorageLinkerItem;
import com.coffin299.unifiedstorage.item.PortableTerminalItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * アイテム登録。
 */
public final class ModItems {
    // アイテム用 DeferredRegister
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(UnifiedStorage.MOD_ID);

    public static final DeferredItem<BlockItem> STORAGE_CONTROLLER = ITEMS.registerSimpleBlockItem(
            "storage_controller",
            ModBlocks.STORAGE_CONTROLLER
    );
    public static final DeferredItem<BlockItem> STORAGE_TERMINAL = ITEMS.registerSimpleBlockItem(
            "storage_terminal",
            ModBlocks.STORAGE_TERMINAL
    );
    public static final DeferredItem<BlockItem> CRAFTING_TERMINAL = ITEMS.registerSimpleBlockItem(
            "crafting_terminal",
            ModBlocks.CRAFTING_TERMINAL
    );
    public static final DeferredItem<BlockItem> STORAGE_INTERFACE = ITEMS.registerSimpleBlockItem(
            "storage_interface",
            ModBlocks.STORAGE_INTERFACE
    );
    public static final DeferredItem<BlockItem> NETWORK_BRIDGE = ITEMS.registerSimpleBlockItem(
            "network_bridge",
            ModBlocks.NETWORK_BRIDGE
    );
    public static final DeferredItem<BlockItem> UNIFIED_CHEST_MUSIC = ITEMS.registerSimpleBlockItem(
            "unified_chest_music",
            ModBlocks.UNIFIED_CHEST_MUSIC
    );
    public static final DeferredItem<BlockItem> NETWORK_IMPORT_CHEST = ITEMS.registerSimpleBlockItem("network_import_chest", ModBlocks.NETWORK_IMPORT_CHEST);
    public static final DeferredItem<BlockItem> NETWORK_EXPORT_CHEST = ITEMS.registerSimpleBlockItem("network_export_chest", ModBlocks.NETWORK_EXPORT_CHEST);
    // 登録用 Linker。スタック不可
    public static final DeferredItem<StorageLinkerItem> STORAGE_LINKER = ITEMS.register(
            "storage_linker",
            () -> new StorageLinkerItem(new Item.Properties().stacksTo(1))
    );
    // 共有音源を参照する専用レコード。スタック不可
    public static final DeferredItem<NetworkMusicDiscItem> NETWORK_MUSIC_DISC = ITEMS.register(
            "network_music_disc",
            () -> new NetworkMusicDiscItem(new Item.Properties().stacksTo(1))
    );
    public static final DeferredItem<PortableTerminalItem> PORTABLE_TERMINAL = ITEMS.register(
            "portable_terminal", () -> new PortableTerminalItem(new Item.Properties())
    );

    private ModItems() {
    }
}
