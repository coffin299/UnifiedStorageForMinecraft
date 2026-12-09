package com.coffin299.unifiedstorage.compat.emi;

import dev.emi.emi.api.recipe.EmiCraftingRecipe;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.recipe.handler.StandardRecipeHandler;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import com.coffin299.unifiedstorage.client.ClientTerminalState;
import com.coffin299.unifiedstorage.menu.CraftingTerminalMenu;
import com.coffin299.unifiedstorage.menu.StorageTerminalMenu;
import com.coffin299.unifiedstorage.networkpacket.C2STerminalPayload;
import com.coffin299.unifiedstorage.networkpacket.TerminalAction;
import dev.emi.emi.api.stack.EmiStack;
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
        List<Slot> list = new ArrayList<>();
        // 3x3 の作業台スロットだけを配置先にする
        for (int i = 1; i < 10; i++) {
            list.add(handler.getSlot(i));
        }
        return list;
    }

    @Override
    public @Nullable Slot getOutputSlot(T handler) {
        // 結果スロットは先頭
        return handler.getSlot(0);
    }

    @Override
    public boolean supportsRecipe(EmiRecipe recipe) {
        // 作業台レシピ以外は対象外
        if (recipe.getCategory() != VanillaEmiRecipeCategories.CRAFTING || !recipe.supportsRecipeTree()) {
            return false;
        }
        // 3x3 に収まるクラフトレシピだけ流し込む
        if (recipe instanceof EmiCraftingRecipe crafting) {
            return crafting.canFit(3, 3);
        }
        return true;
    }

    @Override
    public EmiPlayerInventory getInventory(AbstractContainerScreen<T> screen) {
        List<EmiStack> stacks = new ArrayList<>();
        for (Slot slot : getInputSources(screen.getMenu())) {
            if (slot.hasItem()) stacks.add(EmiStack.of(slot.getItem().copy()));
        }
        ItemStack carried = screen.getMenu().getCarried();
        if (!carried.isEmpty()) stacks.add(EmiStack.of(carried.copy()));
        var sync = ClientTerminalState.last();
        java.util.UUID menuNetwork = screen.getMenu() instanceof StorageTerminalMenu storageMenu ? storageMenu.networkId()
                : screen.getMenu() instanceof CraftingTerminalMenu craftingMenu ? craftingMenu.networkId() : null;
        if (sync != null && sync.networkId().equals(menuNetwork)) {
            for (var entry : sync.entries()) {
                long count = entry.count();
                if (count <= 0) continue;
                ItemStack stack = entry.key().prototype().copy();
                stack.setCount((int) Math.min(Integer.MAX_VALUE, count));
                stacks.add(EmiStack.of(stack));
            }
        }
        return new EmiPlayerInventory(stacks);
    }

    @Override
    public boolean canCraft(EmiRecipe recipe, EmiCraftContext<T> context) {
        // Ingredients may come from the remote network and are not ordinary menu slots.
        return supportsRecipe(recipe)
                && (context.getScreenHandler() instanceof StorageTerminalMenu
                || context.getScreenHandler() instanceof CraftingTerminalMenu);
    }

    @Override
    public boolean craft(EmiRecipe recipe, EmiCraftContext<T> context) {
        if (!canCraft(recipe, context)) return false;
        T menu = context.getScreenHandler();
        if (menu instanceof StorageTerminalMenu terminal) {
            send(terminal.networkId(), terminal.pos(), recipe);
            return true;
        }
        if (menu instanceof CraftingTerminalMenu terminal) {
            send(terminal.networkId(), terminal.pos(), recipe);
            return true;
        }
        return false;
    }

    private static void send(java.util.UUID networkId, net.minecraft.core.BlockPos pos, EmiRecipe recipe) {
        PacketDistributor.sendToServer(new C2STerminalPayload(
                TerminalAction.EMI_FILL, networkId, pos, 0, 0, recipe.getId().toString(), null, null
        ));
    }
}
