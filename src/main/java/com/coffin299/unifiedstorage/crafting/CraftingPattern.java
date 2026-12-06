package com.coffin299.unifiedstorage.crafting;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 保存クラフトパターン。レシピは RecipeManager 由来。
 */
public final class CraftingPattern {
    private final ResourceLocation recipeId;
    private final List<ItemStack> inputs;
    private final List<Integer> counts;
    private final ItemStack output;
    private String name;

    public CraftingPattern(ResourceLocation recipeId, List<ItemStack> inputs, List<Integer> counts, ItemStack output, String name) {
        this.recipeId = recipeId;
        this.inputs = inputs;
        this.counts = counts;
        this.output = output;
        this.name = name;
    }

    public ResourceLocation recipeId() {
        return this.recipeId;
    }

    public List<ItemStack> inputs() {
        return this.inputs;
    }

    public List<Integer> counts() {
        return this.counts;
    }

    public ItemStack output() {
        return this.output;
    }

    public String name() {
        return this.name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putString("recipeId", this.recipeId.toString());
        tag.putString("name", this.name);
        tag.put("output", this.output.save(registries));
        ListTag inputList = new ListTag();
        for (int i = 0; i < this.inputs.size(); i++) {
            CompoundTag entry = new CompoundTag();
            entry.put("stack", this.inputs.get(i).save(registries));
            entry.putInt("count", this.counts.get(i));
            inputList.add(entry);
        }
        tag.put("inputs", inputList);
        return tag;
    }

    public static CraftingPattern load(HolderLookup.Provider registries, CompoundTag tag) {
        ResourceLocation recipeId = ResourceLocation.parse(tag.getString("recipeId"));
        String name = tag.getString("name");
        ItemStack output = ItemStack.parseOptional(registries, tag.getCompound("output"));
        ListTag inputList = tag.getList("inputs", Tag.TAG_COMPOUND);
        List<ItemStack> inputs = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        for (int i = 0; i < inputList.size(); i++) {
            CompoundTag entry = inputList.getCompound(i);
            inputs.add(ItemStack.parseOptional(registries, entry.getCompound("stack")));
            counts.add(entry.getInt("count"));
        }
        return new CraftingPattern(recipeId, inputs, counts, output, name);
    }

    public void write(RegistryFriendlyByteBuf buf) {
        buf.writeResourceLocation(this.recipeId);
        buf.writeUtf(this.name);
        ItemStack.STREAM_CODEC.encode(buf, this.output);
        buf.writeVarInt(this.inputs.size());
        for (int i = 0; i < this.inputs.size(); i++) {
            ItemStack.STREAM_CODEC.encode(buf, this.inputs.get(i));
            buf.writeVarInt(this.counts.get(i));
        }
    }

    public static CraftingPattern read(RegistryFriendlyByteBuf buf) {
        ResourceLocation recipeId = buf.readResourceLocation();
        String name = buf.readUtf();
        ItemStack output = ItemStack.STREAM_CODEC.decode(buf);
        int size = buf.readVarInt();
        List<ItemStack> inputs = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            inputs.add(ItemStack.STREAM_CODEC.decode(buf));
            counts.add(buf.readVarInt());
        }
        return new CraftingPattern(recipeId, inputs, counts, output, name);
    }
}
