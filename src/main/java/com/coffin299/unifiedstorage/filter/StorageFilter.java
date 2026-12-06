package com.coffin299.unifiedstorage.filter;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * ストレージ単位のフィルター。
 * 評価順: 拒否 → 許可 → タグ/Mod → 最小/最大。拒否と許可が競合したら拒否優先。
 */
public final class StorageFilter {
    private final Set<ResourceLocation> allowItems = new LinkedHashSet<>();
    private final Set<ResourceLocation> denyItems = new LinkedHashSet<>();
    private final Set<ResourceLocation> allowTags = new LinkedHashSet<>();
    private final Set<ResourceLocation> denyTags = new LinkedHashSet<>();
    private final Set<String> allowMods = new LinkedHashSet<>();
    private final Set<String> denyMods = new LinkedHashSet<>();
    private int maxCount = -1;
    private int minCount = 0;
    // 抽出時にもフィルターを使うか
    private boolean applyOnExtract = false;

    public Set<ResourceLocation> allowItems() {
        return this.allowItems;
    }

    public Set<ResourceLocation> denyItems() {
        return this.denyItems;
    }

    public Set<ResourceLocation> allowTags() {
        return this.allowTags;
    }

    public Set<ResourceLocation> denyTags() {
        return this.denyTags;
    }

    public Set<String> allowMods() {
        return this.allowMods;
    }

    public Set<String> denyMods() {
        return this.denyMods;
    }

    public int maxCount() {
        return this.maxCount;
    }

    public void setMaxCount(int maxCount) {
        this.maxCount = maxCount;
    }

    public int minCount() {
        return this.minCount;
    }

    public void setMinCount(int minCount) {
        this.minCount = Math.max(0, minCount);
    }

    public boolean applyOnExtract() {
        return this.applyOnExtract;
    }

    public void setApplyOnExtract(boolean applyOnExtract) {
        this.applyOnExtract = applyOnExtract;
    }

    public boolean isEmpty() {
        return this.allowItems.isEmpty()
                && this.denyItems.isEmpty()
                && this.allowTags.isEmpty()
                && this.denyTags.isEmpty()
                && this.allowMods.isEmpty()
                && this.denyMods.isEmpty()
                && this.maxCount < 0
                && this.minCount <= 0;
    }

    /**
     * 収納可否。currentCount はこのストレージ内の同一キー個数。
     */
    public boolean allowsInsert(ItemStack stack, int currentCount) {
        if (stack.isEmpty()) {
            return false;
        }
        // 1. 拒否アイテム
        if (this.matchesItem(this.denyItems, stack)) {
            return false;
        }
        // 2. 拒否タグ
        if (this.matchesAnyTag(this.denyTags, stack)) {
            return false;
        }
        // 3. 拒否 Mod
        if (this.matchesMod(this.denyMods, stack)) {
            return false;
        }
        boolean hasAllowRules = !this.allowItems.isEmpty() || !this.allowTags.isEmpty() || !this.allowMods.isEmpty();
        if (hasAllowRules) {
            boolean allowed = this.matchesItem(this.allowItems, stack)
                    || this.matchesAnyTag(this.allowTags, stack)
                    || this.matchesMod(this.allowMods, stack);
            // 許可ルールがあるなら一致必須
            if (!allowed) {
                return false;
            }
        }
        // 最大保管数
        if (this.maxCount >= 0 && currentCount >= this.maxCount) {
            return false;
        }
        return true;
    }

    /**
     * 抽出可否。applyOnExtract が false なら常に許可。
     */
    public boolean allowsExtract(ItemStack stack, int currentCount) {
        if (!this.applyOnExtract) {
            return true;
        }
        if (stack.isEmpty()) {
            return false;
        }
        if (!this.allowsInsert(stack, 0) && this.isEmpty()) {
            return true;
        }
        // 最小保管数を下回る抽出は拒否
        if (this.minCount > 0 && currentCount <= this.minCount) {
            return false;
        }
        // 拒否ルールに当たるものは抽出しない
        if (this.matchesItem(this.denyItems, stack)
                || this.matchesAnyTag(this.denyTags, stack)
                || this.matchesMod(this.denyMods, stack)) {
            return false;
        }
        boolean hasAllowRules = !this.allowItems.isEmpty() || !this.allowTags.isEmpty() || !this.allowMods.isEmpty();
        if (hasAllowRules) {
            return this.matchesItem(this.allowItems, stack)
                    || this.matchesAnyTag(this.allowTags, stack)
                    || this.matchesMod(this.allowMods, stack);
        }
        return true;
    }

    /**
     * 抽出可能な最大数。最小保管数を残す。
     */
    public int extractableAmount(int currentCount, int requested) {
        if (!this.applyOnExtract || this.minCount <= 0) {
            return requested;
        }
        int remain = currentCount - this.minCount;
        return Math.max(0, Math.min(requested, remain));
    }

    private boolean matchesItem(Set<ResourceLocation> ids, ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return ids.contains(id);
    }

    private boolean matchesMod(Set<String> mods, ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return mods.contains(id.getNamespace());
    }

    private boolean matchesAnyTag(Set<ResourceLocation> tags, ItemStack stack) {
        for (ResourceLocation tagId : tags) {
            TagKey<Item> tag = TagKey.create(net.minecraft.core.registries.Registries.ITEM, tagId);
            if (stack.is(tag)) {
                return true;
            }
        }
        return false;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.put("allowItems", writeIds(this.allowItems));
        tag.put("denyItems", writeIds(this.denyItems));
        tag.put("allowTags", writeIds(this.allowTags));
        tag.put("denyTags", writeIds(this.denyTags));
        tag.put("allowMods", writeStrings(this.allowMods));
        tag.put("denyMods", writeStrings(this.denyMods));
        tag.putInt("maxCount", this.maxCount);
        tag.putInt("minCount", this.minCount);
        tag.putBoolean("applyOnExtract", this.applyOnExtract);
        return tag;
    }

    public static StorageFilter load(CompoundTag tag) {
        StorageFilter filter = new StorageFilter();
        readIds(tag.getList("allowItems", Tag.TAG_STRING), filter.allowItems);
        readIds(tag.getList("denyItems", Tag.TAG_STRING), filter.denyItems);
        readIds(tag.getList("allowTags", Tag.TAG_STRING), filter.allowTags);
        readIds(tag.getList("denyTags", Tag.TAG_STRING), filter.denyTags);
        readStrings(tag.getList("allowMods", Tag.TAG_STRING), filter.allowMods);
        readStrings(tag.getList("denyMods", Tag.TAG_STRING), filter.denyMods);
        filter.maxCount = tag.contains("maxCount") ? tag.getInt("maxCount") : -1;
        filter.minCount = tag.getInt("minCount");
        filter.applyOnExtract = tag.getBoolean("applyOnExtract");
        return filter;
    }

    public void write(RegistryFriendlyByteBuf buf) {
        writeIdBuf(buf, this.allowItems);
        writeIdBuf(buf, this.denyItems);
        writeIdBuf(buf, this.allowTags);
        writeIdBuf(buf, this.denyTags);
        writeStringBuf(buf, this.allowMods);
        writeStringBuf(buf, this.denyMods);
        buf.writeVarInt(this.maxCount);
        buf.writeVarInt(this.minCount);
        buf.writeBoolean(this.applyOnExtract);
    }

    public static StorageFilter read(RegistryFriendlyByteBuf buf) {
        StorageFilter filter = new StorageFilter();
        readIdBuf(buf, filter.allowItems);
        readIdBuf(buf, filter.denyItems);
        readIdBuf(buf, filter.allowTags);
        readIdBuf(buf, filter.denyTags);
        readStringBuf(buf, filter.allowMods);
        readStringBuf(buf, filter.denyMods);
        filter.maxCount = buf.readVarInt();
        filter.minCount = buf.readVarInt();
        filter.applyOnExtract = buf.readBoolean();
        return filter;
    }

    public StorageFilter copy() {
        return load(this.save());
    }

    private static ListTag writeIds(Set<ResourceLocation> ids) {
        ListTag list = new ListTag();
        for (ResourceLocation id : ids) {
            list.add(StringTag.valueOf(id.toString()));
        }
        return list;
    }

    private static ListTag writeStrings(Set<String> values) {
        ListTag list = new ListTag();
        for (String value : values) {
            list.add(StringTag.valueOf(value));
        }
        return list;
    }

    private static void readIds(ListTag list, Set<ResourceLocation> target) {
        target.clear();
        for (int i = 0; i < list.size(); i++) {
            target.add(ResourceLocation.parse(list.getString(i)));
        }
    }

    private static void readStrings(ListTag list, Set<String> target) {
        target.clear();
        for (int i = 0; i < list.size(); i++) {
            target.add(list.getString(i));
        }
    }

    private static void writeIdBuf(RegistryFriendlyByteBuf buf, Set<ResourceLocation> ids) {
        buf.writeVarInt(ids.size());
        for (ResourceLocation id : ids) {
            buf.writeResourceLocation(id);
        }
    }

    private static void readIdBuf(RegistryFriendlyByteBuf buf, Set<ResourceLocation> ids) {
        ids.clear();
        int size = buf.readVarInt();
        for (int i = 0; i < size; i++) {
            ids.add(buf.readResourceLocation());
        }
    }

    private static void writeStringBuf(RegistryFriendlyByteBuf buf, Set<String> values) {
        buf.writeVarInt(values.size());
        for (String value : values) {
            buf.writeUtf(value);
        }
    }

    private static void readStringBuf(RegistryFriendlyByteBuf buf, Set<String> values) {
        values.clear();
        int size = buf.readVarInt();
        for (int i = 0; i < size; i++) {
            values.add(buf.readUtf());
        }
    }

    /**
     * GUI 編集用に許可アイテムをトグルする。
     */
    public void toggleAllowItem(ResourceLocation id) {
        if (!this.allowItems.add(id)) {
            this.allowItems.remove(id);
        }
    }

    public void toggleDenyItem(ResourceLocation id) {
        if (!this.denyItems.add(id)) {
            this.denyItems.remove(id);
        }
    }

    public List<String> describe() {
        List<String> lines = new ArrayList<>();
        lines.add("allow=" + this.allowItems.size());
        lines.add("deny=" + this.denyItems.size());
        return lines;
    }

    @SuppressWarnings("unused")
    private static void keepLookup(HolderLookup.Provider provider) {
        // 将来のコンポーネント付きフィルター拡張用
    }
}
