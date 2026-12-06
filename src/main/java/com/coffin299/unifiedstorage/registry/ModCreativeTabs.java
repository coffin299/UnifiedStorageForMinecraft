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
                        // 全登録アイテムをタブへ載せる
                        output.accept(ModItems.STORAGE_CONTROLLER.get());
                        output.accept(ModItems.STORAGE_TERMINAL.get());
                        output.accept(ModItems.CRAFTING_TERMINAL.get());
                        output.accept(ModItems.STORAGE_INTERFACE.get());
                        output.accept(ModItems.NETWORK_BRIDGE.get());
                        output.accept(ModItems.STORAGE_LINKER.get());
                    })
                    .build()
    );

    private ModCreativeTabs() {
    }
}
