package com.coffin299.unifiedstorage.registry;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Creative Tab。
 */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, UnifiedStorage.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register(
            "main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.unifiedstorage"))
                    .withTabsBefore(CreativeModeTabs.REDSTONE_BLOCKS)
                    .icon(() -> ModItems.STORAGE_CONTROLLER.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        // 操作は Controller と Linker に集約する
                        output.accept(ModItems.STORAGE_CONTROLLER.get());
                        output.accept(ModItems.STORAGE_LINKER.get());
                        output.accept(ModItems.PORTABLE_TERMINAL.get());
                        output.accept(ModItems.UNIFIED_CHEST_MUSIC.get());
                        output.accept(ModItems.NETWORK_IMPORT_CHEST.get());
                        output.accept(ModItems.NETWORK_EXPORT_CHEST.get());
                    })
                    .build()
    );

    private ModCreativeTabs() {
    }
}
