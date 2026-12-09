package com.coffin299.unifiedstorage.registry;

import com.coffin299.unifiedstorage.UnifiedStorage;
import com.coffin299.unifiedstorage.item.LinkerData;
import com.coffin299.unifiedstorage.item.NetworkMusicDiscData;
import net.minecraft.core.component.DataComponentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Linker 選択状態を ItemStack に保存する Data Component。
 */
public final class ModDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(net.minecraft.core.registries.Registries.DATA_COMPONENT_TYPE, UnifiedStorage.MOD_ID);

    // 永続化とネットワーク同期の両方を行う
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<LinkerData>> LINKER_DATA =
            COMPONENTS.registerComponentType(
                    "linker_data",
                    builder -> builder
                            .persistent(LinkerData.CODEC)
                            .networkSynchronized(LinkerData.STREAM_CODEC)
            );

    // Network Music Disc の参照情報
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<NetworkMusicDiscData>> NETWORK_MUSIC_DISC =
            COMPONENTS.registerComponentType(
                    "network_music_disc",
                    builder -> builder
                            .persistent(NetworkMusicDiscData.CODEC)
                            .networkSynchronized(NetworkMusicDiscData.STREAM_CODEC)
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<java.util.UUID>> PORTABLE_NETWORK =
            COMPONENTS.registerComponentType("portable_network", builder -> builder
                    .persistent(net.minecraft.core.UUIDUtil.CODEC)
                    .networkSynchronized(net.minecraft.core.UUIDUtil.STREAM_CODEC));

    private ModDataComponents() {
    }
}
