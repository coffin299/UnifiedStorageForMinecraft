package com.coffin299.unifiedstorage.music.compat;

import com.coffin299.unifiedstorage.UnifiedStorage;
import com.coffin299.unifiedstorage.item.NetworkMusicDiscData;
import com.coffin299.unifiedstorage.music.MusicConfig;
import com.coffin299.unifiedstorage.music.playback.PlaybackManager;
import com.coffin299.unifiedstorage.registry.ModDataComponents;
import com.coffin299.unifiedstorage.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Sophisticated Backpacks / Storage のジュークボックス連携。
 * SophisticatedCore が無い環境でも読み込めるよう、実行時リフレクションで接続する。
 */
public final class SophisticatedBackpackMusicCompat {
    private static final String CORE_MOD_ID = "sophisticatedcore";
    private static boolean registered;
    private static Field storageSoundInfosField;
    private static Method startPlayingBlock;
    private static Method startPlayingEntity;

    private SophisticatedBackpackMusicCompat() {
    }

    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(SophisticatedBackpackMusicCompat::register);
    }

    public static void register() {
        if (registered || !ModList.get().isLoaded(CORE_MOD_ID)) {
            return;
        }
        try {
            Class<?> handlerInterface = Class.forName("net.p3pp3rf1y.sophisticatedcore.api.IDiscHandler");
            Class<?> registry = Class.forName("net.p3pp3rf1y.sophisticatedcore.upgrades.jukebox.DiscHandlerRegistry");
            Class<?> soundHandler = Class.forName("net.p3pp3rf1y.sophisticatedcore.upgrades.jukebox.ServerStorageSoundHandler");
            storageSoundInfosField = soundHandler.getDeclaredField("worldStorageSoundInfos");
            storageSoundInfosField.setAccessible(true);
            startPlayingBlock = findStartPlaying(soundHandler, BlockPos.class);
            startPlayingEntity = findStartPlaying(soundHandler, Vec3.class);
            Object handler = Proxy.newProxyInstance(
                    handlerInterface.getClassLoader(),
                    new Class<?>[] {handlerInterface},
                    SophisticatedBackpackMusicCompat::invokeHandler
            );
            Field handlersField = registry.getDeclaredField("HANDLERS");
            handlersField.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<Object> handlers = (List<Object>) handlersField.get(null);
            // VanillaDiscHandler より先に判定させる
            handlers.add(0, handler);
            registered = true;
            UnifiedStorage.LOGGER.info("Registered Network Music Disc handler for Sophisticated jukebox upgrades");
        } catch (ReflectiveOperationException exception) {
            UnifiedStorage.LOGGER.warn("Failed to register Sophisticated jukebox compatibility", exception);
        }
    }

    public static boolean isStoragePlaying(Level level, UUID storageUuid) {
        if (!registered || storageSoundInfosField == null || storageUuid == null) {
            return false;
        }
        try {
            @SuppressWarnings("unchecked")
            Map<Object, Map<UUID, ?>> worlds = (Map<Object, Map<UUID, ?>>) storageSoundInfosField.get(null);
            Map<UUID, ?> infos = worlds.get(level.dimension());
            return infos != null && infos.containsKey(storageUuid);
        } catch (IllegalAccessException exception) {
            return false;
        }
    }

    private static Object invokeHandler(Object proxy, Method method, Object[] args) throws Throwable {
        String name = method.getName();
        if ("supports".equals(name)) {
            return supports((ItemStack) args[0]);
        }
        if ("getSongInfo".equals(name)) {
            return JukeboxSong.fromStack(((Level) args[1]).registryAccess(), (ItemStack) args[0]);
        }
        if ("getMusicLengthInTicks".equals(name)) {
            return musicLength((ItemStack) args[0]);
        }
        if ("playDisc".equals(name) && args.length == 5) {
            playBlock((ServerLevel) args[0], (BlockPos) args[1], (UUID) args[2], (ItemStack) args[3], (Runnable) args[4]);
            return null;
        }
        if ("playDisc".equals(name) && args.length == 6) {
            playEntity((ServerLevel) args[0], (Vec3) args[1], (UUID) args[2], (ItemStack) args[3], (Integer) args[4], (Runnable) args[5]);
            return null;
        }
        if ("getRandomDisc".equals(name)) {
            return Optional.empty();
        }
        if ("getMusicDiscSize".equals(name)) {
            return 0;
        }
        if ("toString".equals(name)) {
            return "UnifiedStorageNetworkDiscHandler";
        }
        if ("hashCode".equals(name)) {
            return System.identityHashCode(proxy);
        }
        if ("equals".equals(name)) {
            return proxy == args[0];
        }
        return null;
    }

    private static boolean supports(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.NETWORK_MUSIC_DISC.get());
    }

    private static Optional<Integer> musicLength(ItemStack stack) {
        NetworkMusicDiscData data = stack.get(ModDataComponents.NETWORK_MUSIC_DISC.get());
        if (data == null || data.durationSeconds() <= 0.0F) {
            return Optional.empty();
        }
        return Optional.of(Math.max(1, Math.round(data.durationSeconds() * 20.0F)));
    }

    private static void playBlock(ServerLevel level, BlockPos pos, UUID storageUuid, ItemStack disc, Runnable onFinished) {
        if (!MusicConfig.enabled()) {
            return;
        }
        startVanillaBookkeeping(level, pos, storageUuid, disc, onFinished);
        PlaybackManager.startPortable(level, pos, -1, storageUuid, disc, onFinished);
    }

    private static void playEntity(ServerLevel level, Vec3 position, UUID storageUuid, ItemStack disc, int entityId, Runnable onFinished) {
        if (!MusicConfig.enabled()) {
            return;
        }
        startVanillaBookkeeping(level, position, storageUuid, entityId, disc, onFinished);
        PlaybackManager.startPortable(level, BlockPos.containing(position), entityId, storageUuid, disc, onFinished);
    }

    private static void startVanillaBookkeeping(ServerLevel level, BlockPos pos, UUID storageUuid, ItemStack disc, Runnable onFinished) {
        JukeboxSong.fromStack(level.registryAccess(), disc).ifPresent(song -> {
            try {
                startPlayingBlock.invoke(null, level, pos, storageUuid, song, onFinished);
            } catch (ReflectiveOperationException exception) {
                UnifiedStorage.LOGGER.warn("Failed to start Sophisticated jukebox bookkeeping", exception);
            }
        });
    }

    private static void startVanillaBookkeeping(ServerLevel level, Vec3 position, UUID storageUuid, int entityId, ItemStack disc, Runnable onFinished) {
        JukeboxSong.fromStack(level.registryAccess(), disc).ifPresent(song -> {
            try {
                startPlayingEntity.invoke(null, level, position, storageUuid, entityId, song, onFinished);
            } catch (ReflectiveOperationException exception) {
                UnifiedStorage.LOGGER.warn("Failed to start Sophisticated jukebox bookkeeping", exception);
            }
        });
    }

    private static Method findStartPlaying(Class<?> soundHandler, Class<?> positionType) {
        for (Method method : soundHandler.getMethods()) {
            if (!"startPlayingDisc".equals(method.getName())) {
                continue;
            }
            Class<?>[] types = method.getParameterTypes();
            if (types.length == 5 && types[1] == positionType) {
                return method;
            }
            if (types.length == 6 && types[1] == positionType) {
                return method;
            }
        }
        throw new IllegalStateException("startPlayingDisc not found for " + positionType.getName());
    }
}
