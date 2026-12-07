package com.coffin299.unifiedstorage.compat.emi;

import com.coffin299.unifiedstorage.registry.ModItems;
import com.coffin299.unifiedstorage.registry.ModMenus;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.stack.EmiStack;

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
    }
}
