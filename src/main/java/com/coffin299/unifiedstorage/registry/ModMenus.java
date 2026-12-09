package com.coffin299.unifiedstorage.registry;

import com.coffin299.unifiedstorage.UnifiedStorage;
import com.coffin299.unifiedstorage.menu.CraftingTerminalMenu;
import com.coffin299.unifiedstorage.menu.StorageInterfaceMenu;
import com.coffin299.unifiedstorage.menu.StorageTerminalMenu;
import com.coffin299.unifiedstorage.menu.UnifiedChestMusicMenu;
import com.coffin299.unifiedstorage.menu.NetworkExportMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * MenuType 登録。追加データ付きでブロック座標をクライアントへ渡す。
 */
public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, UnifiedStorage.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<StorageTerminalMenu>> STORAGE_TERMINAL =
            MENUS.register("storage_terminal", () -> IMenuTypeExtension.create(StorageTerminalMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<CraftingTerminalMenu>> CRAFTING_TERMINAL =
            MENUS.register("crafting_terminal", () -> IMenuTypeExtension.create(CraftingTerminalMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<StorageInterfaceMenu>> STORAGE_INTERFACE =
            MENUS.register("storage_interface", () -> IMenuTypeExtension.create(StorageInterfaceMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<UnifiedChestMusicMenu>> UNIFIED_CHEST_MUSIC =
            MENUS.register("unified_chest_music", () -> IMenuTypeExtension.create(UnifiedChestMusicMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<NetworkExportMenu>> NETWORK_EXPORT_CHEST =
            MENUS.register("network_export_chest", () -> IMenuTypeExtension.create(NetworkExportMenu::new));

    private ModMenus() {
    }
}
