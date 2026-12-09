package com.coffin299.unifiedstorage.registry;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * Interface をホッパー等から触れるよう IItemHandler を公開する。
 */
public final class ModCapabilities {
    private ModCapabilities() {
    }

    public static void register(RegisterCapabilitiesEvent event) {
        // 面指定なしでも Interface のハンドラを返す
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.STORAGE_INTERFACE.get(),
                (blockEntity, side) -> blockEntity.getItemHandler()
        );
        // Controller もホッパー搬入を受け付ける
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.STORAGE_CONTROLLER.get(),
                (blockEntity, side) -> blockEntity.getItemHandler()
        );
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.NETWORK_CHEST.get(), (blockEntity, side) -> blockEntity.itemHandler());
    }
}
