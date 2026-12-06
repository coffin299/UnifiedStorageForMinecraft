package com.coffin299.unifiedstorage.storage;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.connection.ConnectionType;

import java.util.Objects;

/**
 * 仮想スロットの同一性キー。
 * Item と Data Components が同じなら同一エントリとする。個数は含めない。
 */
public final class ItemStackKey {
    // 個数 1 の原型。表示と照合に使う
    private final ItemStack prototype;
    // ハッシュは prototype のコンポーネント込みハッシュ
    private final int hash;

    private ItemStackKey(ItemStack prototype) {
        this.prototype = prototype;
        this.hash = ItemStack.hashItemAndComponents(prototype);
    }

    /**
     * 空スタックからはキーを作らない。
     */
    public static ItemStackKey of(ItemStack stack) {
        // 空なら null を返し呼び出し側で除外する
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        // 個数を 1 に正規化したコピーを保持する
        ItemStack copy = stack.copy();
        copy.setCount(1);
        return new ItemStackKey(copy);
    }

    public ItemStack prototype() {
        return this.prototype;
    }

    /**
     * 指定個数の表示用スタックを返す。個数はクライアント表示用。
     */
    public ItemStack toStack(int count) {
        ItemStack stack = this.prototype.copy();
        // 表示個数は 1 以上。実スタック上限は超えてよい仮想個数
        stack.setCount(Math.max(1, count));
        return stack;
    }

    public boolean matches(ItemStack stack) {
        // 空は一致しない
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        // コンポーネント込みの同一性
        return ItemStack.isSameItemSameComponents(this.prototype, stack);
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        // ItemStack 全体を保存し Components を落とさない
        return (CompoundTag) this.prototype.save(registries);
    }

    public static ItemStackKey load(HolderLookup.Provider registries, CompoundTag tag) {
        // 保存済み ItemStack からキーを復元する
        ItemStack stack = ItemStack.parseOptional(registries, tag);
        return of(stack);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof ItemStackKey other)) {
            return false;
        }
        return ItemStack.isSameItemSameComponents(this.prototype, other.prototype);
    }

    @Override
    public int hashCode() {
        return this.hash;
    }

    @Override
    public String toString() {
        return "ItemStackKey{" + this.prototype + "}";
    }

    /**
     * ネットワーク送信用。個数は呼び出し側で別送する。
     */
    public static void write(net.minecraft.network.RegistryFriendlyByteBuf buf, ItemStackKey key) {
        ItemStack.STREAM_CODEC.encode(buf, key.prototype);
    }

    public static ItemStackKey read(net.minecraft.network.RegistryFriendlyByteBuf buf) {
        ItemStack stack = ItemStack.STREAM_CODEC.decode(buf);
        return of(stack);
    }

    /**
     * 未使用だがハッシュ比較の一貫性確認用。
     */
    public static boolean same(ItemStack a, ItemStack b) {
        return ItemStack.isSameItemSameComponents(a, b);
    }

    static {
        // ConnectionType 参照をコンパイル時に固定し NeoForge 依存を明示する
        Objects.requireNonNull(ConnectionType.NEOFORGE);
        Objects.requireNonNull(NbtOps.INSTANCE);
    }
}
