package com.coffin299.unifiedstorage;

import com.coffin299.unifiedstorage.music.MusicConfig;
import com.coffin299.unifiedstorage.music.compat.SophisticatedBackpackMusicCompat;
import com.coffin299.unifiedstorage.networkpacket.ModPayloads;
import com.coffin299.unifiedstorage.registry.ModBlockEntities;
import com.coffin299.unifiedstorage.registry.ModBlocks;
import com.coffin299.unifiedstorage.registry.ModCapabilities;
import com.coffin299.unifiedstorage.registry.ModCreativeTabs;
import com.coffin299.unifiedstorage.registry.ModDataComponents;
import com.coffin299.unifiedstorage.registry.ModItems;
import com.coffin299.unifiedstorage.registry.ModMenus;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/**
 * Unified Storage のエントリポイント。
 * 各 DeferredRegister とイベント購読をここで束ねる。
 */
@Mod(UnifiedStorage.MOD_ID)
public class UnifiedStorage {
    // mods.toml と一致させる Mod ID
    public static final String MOD_ID = "unifiedstorage";
    // 共通ロガー
    public static final Logger LOGGER = LogUtils.getLogger();

    public UnifiedStorage(IEventBus modEventBus, ModContainer modContainer) {
        // ブロック登録
        ModBlocks.BLOCKS.register(modEventBus);
        // アイテム登録
        ModItems.ITEMS.register(modEventBus);
        // BlockEntity 登録
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        // Menu 登録
        ModMenus.MENUS.register(modEventBus);
        // Creative Tab 登録
        ModCreativeTabs.TABS.register(modEventBus);
        // Linker 用 Data Component 登録
        ModDataComponents.COMPONENTS.register(modEventBus);

        // Capability 登録
        modEventBus.addListener(ModCapabilities::register);
        // Payload 登録
        modEventBus.addListener(ModPayloads::register);
        // 音楽機能の SERVER 設定。ストレージ機能とは独立
        modContainer.registerConfig(ModConfig.Type.SERVER, MusicConfig.SPEC);
        // Sophisticated Backpacks があるときだけディスク再生を接続する
        modEventBus.addListener(SophisticatedBackpackMusicCompat::onCommonSetup);
    }
}
