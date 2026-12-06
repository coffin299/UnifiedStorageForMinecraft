package com.coffin299.unifiedstorage.crafting;

import com.coffin299.unifiedstorage.network.NetworkRuntime;
import com.coffin299.unifiedstorage.network.StorageNetwork;
import com.coffin299.unifiedstorage.storage.ItemStackKey;
import com.coffin299.unifiedstorage.storage.NetworkTransferService;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * RecipeManager を使ったクラフト実行。ハードコードしない。
 */
public final class CraftingService {
    private CraftingService() {
    }

    public static Optional<RecipeHolder<CraftingRecipe>> findRecipe(ServerLevel level, CraftingInput input) {
        RecipeManager manager = level.getRecipeManager();
        return manager.getRecipeFor(RecipeType.CRAFTING, input, level);
    }

    public static ItemStack assemble(ServerLevel level, CraftingInput input) {
        return findRecipe(level, input)
                .map(holder -> holder.value().assemble(input, level.registryAccess()))
                .orElse(ItemStack.EMPTY);
    }

    /**
     * グリッド結果を取り、材料を減らし、残アイテムを返却し、ネットワークから補充する。
     */
    public static ItemStack takeResult(
            ServerLevel level,
            UUID networkId,
            TransientCraftingContainer grid,
            Player player,
            boolean refill
    ) {
        CraftingInput.Positioned positioned = grid.asPositionedCraftInput();
        CraftingInput input = positioned.input();
        Optional<RecipeHolder<CraftingRecipe>> recipe = findRecipe(level, input);
        if (recipe.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack result = recipe.get().value().assemble(input, level.registryAccess());
        if (result.isEmpty()) {
            return ItemStack.EMPTY;
        }
        NonNullList<ItemStack> remaining = recipe.get().value().getRemainingItems(input);
        // 各スロットから 1 個消費
        for (int i = 0; i < grid.getContainerSize(); i++) {
            ItemStack slot = grid.getItem(i);
            if (!slot.isEmpty()) {
                slot.shrink(1);
                grid.setItem(i, slot);
            }
        }
        NetworkTransferService transfer = NetworkRuntime.transfer();
        for (ItemStack leftover : remaining) {
            if (leftover.isEmpty()) {
                continue;
            }
            ItemStack notInserted = transfer.insert(level.getServer(), networkId, leftover);
            if (!notInserted.isEmpty()) {
                player.getInventory().placeItemBackInInventory(notInserted);
            }
        }
        if (refill) {
            refillGrid(level, networkId, grid, input);
        }
        return result;
    }

    public static void refillGrid(ServerLevel level, UUID networkId, TransientCraftingContainer grid, CraftingInput previous) {
        NetworkTransferService transfer = NetworkRuntime.transfer();
        for (int i = 0; i < grid.getContainerSize(); i++) {
            if (!grid.getItem(i).isEmpty()) {
                continue;
            }
            ItemStack needed = previous.getItem(i);
            if (needed.isEmpty()) {
                continue;
            }
            ItemStack extracted = transfer.extract(level.getServer(), networkId, ItemStackKey.of(needed), 1);
            if (!extracted.isEmpty()) {
                grid.setItem(i, extracted);
            }
        }
    }

    /**
     * パターンまたは現在グリッドから 1 レシピ分をネットワーク素材でクラフトする。
     */
    public static ItemStack craftOnce(ServerLevel level, StorageNetwork network, CraftingInput input, Player player) {
        Optional<RecipeHolder<CraftingRecipe>> recipe = findRecipe(level, input);
        if (recipe.isEmpty()) {
            return ItemStack.EMPTY;
        }
        Map<ItemStackKey, Integer> needed = new LinkedHashMap<>();
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStackKey key = ItemStackKey.of(stack);
            needed.merge(key, 1, Integer::sum);
        }
        NetworkTransferService transfer = NetworkRuntime.transfer();
        List<ItemStack> extracted = new ArrayList<>();
        for (Map.Entry<ItemStackKey, Integer> entry : needed.entrySet()) {
            ItemStack taken = transfer.extract(level.getServer(), network.id(), entry.getKey(), entry.getValue());
            if (taken.getCount() < entry.getValue()) {
                // 不足なら全部戻す
                if (!taken.isEmpty()) {
                    transfer.insert(level.getServer(), network.id(), taken);
                }
                for (ItemStack previous : extracted) {
                    transfer.insert(level.getServer(), network.id(), previous);
                }
                return ItemStack.EMPTY;
            }
            extracted.add(taken);
        }
        ItemStack result = recipe.get().value().assemble(input, level.registryAccess());
        NonNullList<ItemStack> remaining = recipe.get().value().getRemainingItems(input);
        for (ItemStack leftover : remaining) {
            if (!leftover.isEmpty()) {
                ItemStack notInserted = transfer.insert(level.getServer(), network.id(), leftover);
                if (!notInserted.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(notInserted);
                }
            }
        }
        return result;
    }

    public static CraftingPattern createPattern(ServerLevel level, TransientCraftingContainer grid, String name) {
        CraftingInput input = grid.asCraftInput();
        Optional<RecipeHolder<CraftingRecipe>> recipe = findRecipe(level, input);
        if (recipe.isEmpty()) {
            return null;
        }
        List<ItemStack> inputs = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        Map<ItemStackKey, Integer> merged = new LinkedHashMap<>();
        Map<ItemStackKey, ItemStack> proto = new LinkedHashMap<>();
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStackKey key = ItemStackKey.of(stack);
            merged.merge(key, 1, Integer::sum);
            proto.putIfAbsent(key, stack.copyWithCount(1));
        }
        for (Map.Entry<ItemStackKey, Integer> entry : merged.entrySet()) {
            inputs.add(proto.get(entry.getKey()));
            counts.add(entry.getValue());
        }
        ItemStack output = recipe.get().value().assemble(input, level.registryAccess());
        String patternName = name == null || name.isBlank() ? output.getHoverName().getString() : name;
        return new CraftingPattern(recipe.get().id(), inputs, counts, output, patternName);
    }

    public static CraftingInput inputFromPattern(CraftingPattern pattern) {
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < pattern.inputs().size(); i++) {
            ItemStack proto = pattern.inputs().get(i);
            int count = pattern.counts().get(i);
            for (int c = 0; c < count; c++) {
                items.add(proto.copyWithCount(1));
            }
        }
        while (items.size() < 9) {
            items.add(ItemStack.EMPTY);
        }
        if (items.size() > 9) {
            items = items.subList(0, 9);
        }
        return CraftingInput.of(3, 3, items);
    }
}
