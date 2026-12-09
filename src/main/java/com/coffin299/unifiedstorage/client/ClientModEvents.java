package com.coffin299.unifiedstorage.client;

import com.coffin299.unifiedstorage.UnifiedStorage;
import com.coffin299.unifiedstorage.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * クライアント専用登録。
 */
@EventBusSubscriber(modid = UnifiedStorage.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.STORAGE_TERMINAL.get(), StorageTerminalScreen::new);
        event.register(ModMenus.CRAFTING_TERMINAL.get(), CraftingTerminalScreen::new);
        event.register(ModMenus.STORAGE_INTERFACE.get(), StorageInterfaceScreen::new);
        event.register(ModMenus.UNIFIED_CHEST_MUSIC.get(), UnifiedChestMusicScreen::new);
        event.register(ModMenus.NETWORK_EXPORT_CHEST.get(), NetworkExportScreen::new);
    }
}
