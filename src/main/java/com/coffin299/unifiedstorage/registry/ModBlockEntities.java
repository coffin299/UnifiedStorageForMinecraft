package com.coffin299.unifiedstorage.registry;

import com.coffin299.unifiedstorage.UnifiedStorage;
import com.coffin299.unifiedstorage.blockentity.CraftingTerminalBlockEntity;
import com.coffin299.unifiedstorage.blockentity.NetworkBridgeBlockEntity;
import com.coffin299.unifiedstorage.blockentity.StorageControllerBlockEntity;
import com.coffin299.unifiedstorage.blockentity.StorageInterfaceBlockEntity;
import com.coffin299.unifiedstorage.blockentity.StorageTerminalBlockEntity;
import com.coffin299.unifiedstorage.blockentity.UnifiedChestMusicBlockEntity;
import com.coffin299.unifiedstorage.blockentity.NetworkChestBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * BlockEntity 登録。
 */
public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, UnifiedStorage.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StorageControllerBlockEntity>> STORAGE_CONTROLLER =
            BLOCK_ENTITIES.register(
                    "storage_controller",
                    () -> BlockEntityType.Builder.of(
                            StorageControllerBlockEntity::new,
                            ModBlocks.STORAGE_CONTROLLER.get()
                    ).build(null)
            );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StorageTerminalBlockEntity>> STORAGE_TERMINAL =
            BLOCK_ENTITIES.register(
                    "storage_terminal",
                    () -> BlockEntityType.Builder.of(
                            StorageTerminalBlockEntity::new,
                            ModBlocks.STORAGE_TERMINAL.get()
                    ).build(null)
            );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CraftingTerminalBlockEntity>> CRAFTING_TERMINAL =
            BLOCK_ENTITIES.register(
                    "crafting_terminal",
                    () -> BlockEntityType.Builder.of(
                            CraftingTerminalBlockEntity::new,
                            ModBlocks.CRAFTING_TERMINAL.get()
                    ).build(null)
            );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StorageInterfaceBlockEntity>> STORAGE_INTERFACE =
            BLOCK_ENTITIES.register(
                    "storage_interface",
                    () -> BlockEntityType.Builder.of(
                            StorageInterfaceBlockEntity::new,
                            ModBlocks.STORAGE_INTERFACE.get()
                    ).build(null)
            );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NetworkBridgeBlockEntity>> NETWORK_BRIDGE =
            BLOCK_ENTITIES.register(
                    "network_bridge",
                    () -> BlockEntityType.Builder.of(
                            NetworkBridgeBlockEntity::new,
                            ModBlocks.NETWORK_BRIDGE.get()
                    ).build(null)
            );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<UnifiedChestMusicBlockEntity>> UNIFIED_CHEST_MUSIC =
            BLOCK_ENTITIES.register(
                    "unified_chest_music",
                    () -> BlockEntityType.Builder.of(
                            UnifiedChestMusicBlockEntity::new,
                            ModBlocks.UNIFIED_CHEST_MUSIC.get()
                    ).build(null)
            );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NetworkChestBlockEntity>> NETWORK_CHEST = BLOCK_ENTITIES.register(
            "network_chest", () -> BlockEntityType.Builder.of(NetworkChestBlockEntity::new,
                    ModBlocks.NETWORK_IMPORT_CHEST.get(), ModBlocks.NETWORK_EXPORT_CHEST.get()).build(null));

    private ModBlockEntities() {
    }
}
