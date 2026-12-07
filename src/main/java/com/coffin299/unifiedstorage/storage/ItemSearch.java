package com.coffin299.unifiedstorage.storage;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.text.Normalizer;
import java.util.Locale;

/**
 * 一覧検索。表示名、翻訳キー、アイテム ID をまとめて照合する。
 */
public final class ItemSearch {
    private ItemSearch() {
    }

    /**
     * 検索語が空なら全件一致とする。
     */
    public static boolean matches(ItemStack stack, String query) {
        String needle = normalize(query);
        // 空検索は絞り込まない
        if (needle.isEmpty() || stack == null || stack.isEmpty()) {
            return needle.isEmpty();
        }
        return haystack(stack).contains(needle);
    }

    /**
     * 画面に出る名前と内部名を一つの検索文字列へまとめる。
     */
    public static String haystack(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        // クライアントではプレイヤーの言語名になる
        String hover = stack.getHoverName().getString();
        String description = stack.getDescriptionId();
        String path = id.getPath().replace('_', ' ');
        return normalize(hover + " " + description + " " + id + " " + path + " " + id.getNamespace());
    }

    /**
     * 全角半角とカタカナひらがなの差を吸収する。
     */
    public static String normalize(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        // 全角英数を半角へ寄せてから小文字化する
        String folded = Normalizer.normalize(text, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
        StringBuilder out = new StringBuilder(folded.length());
        for (int i = 0; i < folded.length(); i++) {
            char character = folded.charAt(i);
            // カタカナはひらがなへ寄せ、読みの差でもヒットさせる
            if (character >= 'ァ' && character <= 'ヶ') {
                character = (char) (character - 0x60);
            }
            out.append(character);
        }
        return out.toString().trim();
    }
}
