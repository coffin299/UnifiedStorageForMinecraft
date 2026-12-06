package com.coffin299.unifiedstorage.networkpacket;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/**
 * 表示フィルター。
 */
public enum ViewFilter {
    ALL,
    BLOCKS,
    FOOD,
    TOOLS,
    ARMOR,
    OTHER;

    public ViewFilter next() {
        return switch (this) {
            case ALL -> BLOCKS;
            case BLOCKS -> FOOD;
            case FOOD -> TOOLS;
            case TOOLS -> ARMOR;
            case ARMOR -> OTHER;
            case OTHER -> ALL;
        };
    }

    public boolean matches(ItemStack stack, String modFilter, String tagFilter) {
        if (modFilter != null && !modFilter.isBlank()) {
            String ns = BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace();
            if (!ns.equalsIgnoreCase(modFilter)) {
                return false;
            }
        }
        if (tagFilter != null && !tagFilter.isBlank()) {
            boolean tagged = stack.getItemHolder().tags().anyMatch(tag -> tag.location().toString().contains(tagFilter)
                    || tag.location().getPath().contains(tagFilter));
            if (!tagged) {
                return false;
            }
        }
        return switch (this) {
            case ALL -> true;
            case BLOCKS -> stack.getItem() instanceof BlockItem;
            case FOOD -> stack.getFoodProperties(null) != null;
            case TOOLS -> stack.getMaxDamage() > 0 && !(stack.getItem() instanceof net.minecraft.world.item.ArmorItem);
            case ARMOR -> stack.getItem() instanceof net.minecraft.world.item.ArmorItem;
            case OTHER -> !(stack.getItem() instanceof BlockItem)
                    && stack.getFoodProperties(null) == null
                    && stack.getMaxDamage() <= 0;
        };
    }
}
