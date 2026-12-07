package com.coffin299.unifiedstorage.item;

import com.coffin299.unifiedstorage.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.EitherHolder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxPlayable;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.core.component.DataComponents;

import java.util.List;

/**
 * 共有ライブラリの音源 UUID を参照する専用レコード。
 */
public class NetworkMusicDiscItem extends Item {
    public static final ResourceKey<net.minecraft.world.item.JukeboxSong> SONG_KEY = ResourceKey.create(
            Registries.JUKEBOX_SONG,
            ResourceLocation.fromNamespaceAndPath("unifiedstorage", "network_disc")
    );

    public NetworkMusicDiscItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(NetworkMusicDiscData data) {
        ItemStack stack = new ItemStack(com.coffin299.unifiedstorage.registry.ModItems.NETWORK_MUSIC_DISC.get());
        stack.set(ModDataComponents.NETWORK_MUSIC_DISC.get(), data);
        stack.set(DataComponents.JUKEBOX_PLAYABLE, new JukeboxPlayable(new EitherHolder<>(SONG_KEY), false));
        if (data != null && data.isBound() && data.title() != null && !data.title().isBlank()) {
            // 排出時の表示名を曲名にする
            stack.set(DataComponents.ITEM_NAME, Component.literal(data.title()));
        }
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        NetworkMusicDiscData data = stack.get(ModDataComponents.NETWORK_MUSIC_DISC.get());
        if (data != null && data.isBound() && data.title() != null && !data.title().isBlank()) {
            // 既存ディスクも曲名で表示する
            return Component.literal(data.title());
        }
        return super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        NetworkMusicDiscData data = stack.get(ModDataComponents.NETWORK_MUSIC_DISC.get());
        if (data == null || !data.isBound()) {
            tooltip.add(Component.translatable("tooltip.unifiedstorage.disc.missing").withStyle(ChatFormatting.RED));
            return;
        }
        tooltip.add(Component.translatable("tooltip.unifiedstorage.disc.artist", data.artist()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.unifiedstorage.disc.duration", formatDuration(data.durationSeconds())).withStyle(ChatFormatting.DARK_GRAY));
    }

    public static String formatDuration(float seconds) {
        int total = Math.max(0, Math.round(seconds));
        int minutes = total / 60;
        int remain = total % 60;
        return minutes + ":" + (remain < 10 ? "0" : "") + remain;
    }
}
