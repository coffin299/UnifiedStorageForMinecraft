package com.coffin299.unifiedstorage.compat.emi;

import com.coffin299.unifiedstorage.client.ClientTerminalState;
import com.coffin299.unifiedstorage.menu.StorageTerminalMenu;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.recipe.handler.StandardRecipeHandler;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 統合 GUI とクラフト GUI を作業台として扱う。スロット配置は結果 0、作業台 1-9、所持品 10-45。
 */
public final class TerminalCraftingRecipeHandler<T extends AbstractContainerMenu> implements StandardRecipeHandler<T> {
    @Override
    public List<Slot> getInputSources(T handler) {
        List<Slot> list = new ArrayList<>();
        // 作業台に残っている材料も移し替え元にする
        for (int i = 1; i < 10; i++) {
            list.add(handler.getSlot(i));
        }
        // プレイヤー所持品とホットバーを材料元にする
        for (int i = 10; i < 46; i++) {
            list.add(handler.getSlot(i));
        }
        return list;
    }

    @Override
    public List<Slot> getCraftingSlots(T handler) {
        // 統合 GUI の一覧タブ以外では作業台が使えないので流し込み対象にしない
        if (handler instanceof StorageTerminalMenu && ClientTerminalState.tab() != 0) {
            return List.of();
        }
        List<Slot> list = new ArrayList<>();
        // 3x3 の作業台スロットだけを配置先にする
        for (int i = 1; i < 10; i++) {
            list.add(handler.getSlot(i));
        }
        return list;
    }

    @Override
    public @Nullable Slot getOutputSlot(T handler) {
        // 統合 GUI の一覧タブ以外では結果枠も対象外
        if (handler instanceof StorageTerminalMenu && ClientTerminalState.tab() != 0) {
            return null;
        }
        // 結果スロットは先頭
        return handler.getSlot(0);
    }

    @Override
    public boolean supportsRecipe(EmiRecipe recipe) {
        // 作業台レシピで、材料ツリーを持てるものだけ対象にする
        return recipe.getCategory() == VanillaEmiRecipeCategories.CRAFTING && recipe.supportsRecipeTree();
    }
}
