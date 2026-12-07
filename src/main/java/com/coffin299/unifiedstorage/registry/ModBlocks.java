package com.coffin299.unifiedstorage.registry;

import com.coffin299.unifiedstorage.UnifiedStorage;
import com.coffin299.unifiedstorage.block.CraftingTerminalBlock;
import com.coffin299.unifiedstorage.block.NetworkBridgeBlock;
import com.coffin299.unifiedstorage.block.StorageControllerBlock;
import com.coffin299.unifiedstorage.block.StorageInterfaceBlock;
import com.coffin299.unifiedstorage.block.StorageTerminalBlock;
import com.coffin299.unifiedstorage.block.UnifiedChestMusicBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * ブロック登録。
 */
public final class ModBlocks {
    // ブロック用 DeferredRegister
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(UnifiedStorage.MOD_ID);

    // ネットワーク中核
    public static final DeferredBlock<StorageControllerBlock> STORAGE_CONTROLLER = BLOCKS.register(
            "storage_controller",
            () -> new StorageControllerBlock(machineProperties())
    );
    // 通常ターミナル
    public static final DeferredBlock<StorageTerminalBlock> STORAGE_TERMINAL = BLOCKS.register(
            "storage_terminal",
            () -> new StorageTerminalBlock(machineProperties())
    );
    // クラフト専用ターミナル
    public static final DeferredBlock<CraftingTerminalBlock> CRAFTING_TERMINAL = BLOCKS.register(
            "crafting_terminal",
            () -> new CraftingTerminalBlock(machineProperties())
    );
    // 自動搬入出
    public static final DeferredBlock<StorageInterfaceBlock> STORAGE_INTERFACE = BLOCKS.register(
            "storage_interface",
            () -> new StorageInterfaceBlock(machineProperties())
    );
    // ネットワーク間接続
    public static final DeferredBlock<NetworkBridgeBlock> NETWORK_BRIDGE = BLOCKS.register(
            "network_bridge",
            () -> new NetworkBridgeBlock(machineProperties())
    );
    // 音楽共有ブロック。ストレージネットワークには参加しない
    public static final DeferredBlock<UnifiedChestMusicBlock> UNIFIED_CHEST_MUSIC = BLOCKS.register(
            "unified_chest_music",
            () -> new UnifiedChestMusicBlock(machineProperties())
    );

    private ModBlocks() {
    }

    /**
     * 機械系ブロック共通プロパティ。
     */
    private static BlockBehaviour.Properties machineProperties() {
        // 鉄ブロック相当の硬さと金属音
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(3.5F)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops();
    }
}
