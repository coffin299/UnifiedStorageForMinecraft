package com.coffin299.unifiedstorage.compat.emi;

import com.coffin299.unifiedstorage.client.CraftingTerminalScreen;
import com.coffin299.unifiedstorage.client.StorageTerminalScreen;
import com.coffin299.unifiedstorage.registry.ModItems;
import com.coffin299.unifiedstorage.registry.ModMenus;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/**
 * EMI 向けの作業台認識。EMI が無い環境ではこのクラスは読まれない。
 */
@EmiEntrypoint
public final class UnifiedStorageEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        // Controller / Terminal / Crafting Terminal をクラフト作業台として出す
        registry.addWorkstation(VanillaEmiRecipeCategories.CRAFTING, EmiStack.of(ModItems.STORAGE_CONTROLLER.get()));
        registry.addWorkstation(VanillaEmiRecipeCategories.CRAFTING, EmiStack.of(ModItems.STORAGE_TERMINAL.get()));
        registry.addWorkstation(VanillaEmiRecipeCategories.CRAFTING, EmiStack.of(ModItems.CRAFTING_TERMINAL.get()));
        // 統合 GUI の 3x3 へレシピを流し込めるようにする
        registry.addRecipeHandler(
                ModMenus.STORAGE_TERMINAL.get(),
                new TerminalCraftingRecipeHandler<>()
        );
        // クラフト GUI の 3x3 へレシピを流し込めるようにする
        registry.addRecipeHandler(
                ModMenus.CRAFTING_TERMINAL.get(),
                new TerminalCraftingRecipeHandler<>()
        );
        // 独自 GUI の範囲を EMI に渡し、レシピ画面から作業台として扱えるようにする
        registry.addScreenBoundsProvider(StorageTerminalScreen.class, screen -> boundsOf(screen));
        registry.addScreenBoundsProvider(CraftingTerminalScreen.class, screen -> boundsOf(screen));
        // GUI 本体の上には EMI の一覧を重ねない
        registry.addExclusionArea(StorageTerminalScreen.class, (screen, bounds) -> bounds.accept(boundsOf(screen)));
        registry.addExclusionArea(CraftingTerminalScreen.class, (screen, bounds) -> bounds.accept(boundsOf(screen)));
    }

    private static Bounds boundsOf(AbstractContainerScreen<?> screen) {
        // 左上とサイズから、EMI が避けたり掴んだりする矩形を作る
        return new Bounds(screen.getGuiLeft(), screen.getGuiTop(), screen.getXSize(), screen.getYSize());
    }
}
