package com.coffin299.unifiedstorage.crafting;

import com.coffin299.unifiedstorage.network.StorageNetwork;
import com.coffin299.unifiedstorage.storage.ItemStackKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;

import java.util.ArrayList;
import java.util.List;

/**
 * 複数段階クラフトの拡張点。初期版は単一レシピを確実に計画する。
 * 不足素材に対応するパターンがあれば再帰計画を組める構造にする。
 */
public final class CraftingPlanner {
    private CraftingPlanner() {
    }

    public static Plan plan(ServerLevel level, StorageNetwork network, CraftingInput input) {
        Plan plan = new Plan();
        plan.steps.add(input);
        // 不足検出は実行時に CraftingService が行う。ここでは手順だけ保持する
        for (CraftingPattern pattern : network.patterns()) {
            if (pattern.recipeId() != null) {
                plan.availablePatterns.add(pattern);
            }
        }
        return plan;
    }

    /**
     * 不足キーに対し保存パターンがあれば中間レシピを追加する拡張フック。
     */
    public static void expandIfPatternExists(Plan plan, ItemStackKey missing) {
        for (CraftingPattern pattern : plan.availablePatterns) {
            if (ItemStackKey.of(pattern.output()) != null && ItemStackKey.of(pattern.output()).equals(missing)) {
                plan.steps.add(0, CraftingService.inputFromPattern(pattern));
                return;
            }
        }
    }

    public static final class Plan {
        public final List<CraftingInput> steps = new ArrayList<>();
        public final List<CraftingPattern> availablePatterns = new ArrayList<>();
    }

    public static boolean hasOutput(ItemStack stack) {
        return stack != null && !stack.isEmpty();
    }
}
