package com.coffin299.unifiedstorage.music.playback;

import com.coffin299.unifiedstorage.UnifiedStorage;
import com.coffin299.unifiedstorage.item.NetworkMusicDiscData;
import com.coffin299.unifiedstorage.music.MusicConfig;
import com.coffin299.unifiedstorage.music.MusicLibrary;
import com.coffin299.unifiedstorage.music.MusicTrack;
import com.coffin299.unifiedstorage.music.audio.AudioDecoder;
import com.coffin299.unifiedstorage.music.audio.DecodedAudio;
import com.coffin299.unifiedstorage.music.compat.SophisticatedBackpackMusicCompat;
import com.coffin299.unifiedstorage.music.packet.S2CAudioChunkPayload;
import com.coffin299.unifiedstorage.music.packet.S2CListenerJoinPayload;
import com.coffin299.unifiedstorage.music.packet.S2CListenerLeavePayload;
import com.coffin299.unifiedstorage.music.packet.S2CPlaybackStartPayload;
import com.coffin299.unifiedstorage.music.packet.S2CPlaybackStopPayload;
import com.coffin299.unifiedstorage.music.packet.S2CPlaybackSyncPayload;
import com.coffin299.unifiedstorage.registry.ModDataComponents;
import com.coffin299.unifiedstorage.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.neoforged.neoforge.network.PacketDistributor;

import java.nio.file.Files;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * サーバー中継の再生セッション管理。
 */
public final class PlaybackManager {
    private static final Map<GlobalPos, PlaybackSession> SESSIONS = new ConcurrentHashMap<>();
    private static final Set<GlobalPos> JUKEBOXES = ConcurrentHashMap.newKeySet();
    private static final Set<GlobalPos> STARTING = ConcurrentHashMap.newKeySet();
    // 再生し終えたジュークボックス。ディスクが残っていても同じ曲を即再開しない
    private static final Map<GlobalPos, UUID> FINISHED = new ConcurrentHashMap<>();
    // デコード失敗した曲。ディスクを抜くまで再試行しない
    private static final Map<GlobalPos, UUID> FAILED = new ConcurrentHashMap<>();
    private static final ExecutorService DECODE_POOL = Executors.newFixedThreadPool(2);
    // Sophisticated Backpacks のジュークボックス再生。キーはストレージ UUID
    private static final Map<UUID, PlaybackSession> BACKPACK_SESSIONS = new ConcurrentHashMap<>();
    private static final Set<UUID> BACKPACK_STARTING = ConcurrentHashMap.newKeySet();
    // 連続再生で古いデコード結果が新しいセッションを上書きしないための世代番号
    private static final Map<UUID, Integer> BACKPACK_GENERATION = new ConcurrentHashMap<>();

    private PlaybackManager() {
    }

    public static void trackJukebox(ServerLevel level, BlockPos pos) {
        JUKEBOXES.add(GlobalPos.of(level.dimension(), pos.immutable()));
    }

    public static void untrackJukebox(ServerLevel level, BlockPos pos) {
        GlobalPos key = GlobalPos.of(level.dimension(), pos.immutable());
        JUKEBOXES.remove(key);
        FINISHED.remove(key);
        FAILED.remove(key);
        stop(key);
    }

    public static void scanNearPlayers(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            for (ServerPlayer player : level.players()) {
                int chunkX = player.chunkPosition().x;
                int chunkZ = player.chunkPosition().z;
                // 再生距離 64 を覆うチャンク半径
                for (int x = chunkX - 4; x <= chunkX + 4; x++) {
                    for (int z = chunkZ - 4; z <= chunkZ + 4; z++) {
                        if (!level.hasChunk(x, z)) {
                            continue;
                        }
                        scanChunk(level, level.getChunk(x, z));
                    }
                }
            }
        }
    }

    public static void scanChunk(ServerLevel level, net.minecraft.world.level.chunk.LevelChunk chunk) {
        for (BlockEntity entity : chunk.getBlockEntities().values()) {
            if (entity instanceof JukeboxBlockEntity) {
                trackJukebox(level, entity.getBlockPos());
            }
        }
    }

    public static void unloadChunk(ServerLevel level, net.minecraft.world.level.ChunkPos chunkPos) {
        Iterator<GlobalPos> iterator = JUKEBOXES.iterator();
        while (iterator.hasNext()) {
            GlobalPos pos = iterator.next();
            if (pos.dimension().equals(level.dimension()) && chunkPos.equals(new net.minecraft.world.level.ChunkPos(pos.pos()))) {
                iterator.remove();
                FINISHED.remove(pos);
                FAILED.remove(pos);
                stop(pos);
            }
        }
    }

    public static void tick(MinecraftServer server) {
        if (!MusicConfig.enabled()) {
            stopAll();
            return;
        }
        // Chunk 監視漏れでも、プレイヤー周辺のジュークボックスを毎 tick 拾う
        scanNearPlayers(server);
        for (GlobalPos key : Set.copyOf(JUKEBOXES)) {
            ServerLevel level = server.getLevel(key.dimension());
            if (level == null || !level.isLoaded(key.pos())) {
                stop(key);
                continue;
            }
            BlockEntity entity = level.getBlockEntity(key.pos());
            if (!(entity instanceof JukeboxBlockEntity jukebox)) {
                untrackJukebox(level, key.pos());
                continue;
            }
            ItemStack stack = jukebox.getTheItem();
            PlaybackSession session = SESSIONS.get(key);
            if (isNetworkDisc(stack)) {
                UUID trackId = trackIdOf(stack);
                UUID finishedTrack = FINISHED.get(key);
                UUID failedTrack = FAILED.get(key);
                if (finishedTrack != null && finishedTrack.equals(trackId)) {
                    // 同じディスクが残っているだけなので再開しない
                    continue;
                }
                if (failedTrack != null && failedTrack.equals(trackId)) {
                    // デコード失敗後は同じディスクのまま再試行しない
                    continue;
                }
                if (finishedTrack != null) {
                    FINISHED.remove(key);
                }
                if (failedTrack != null) {
                    FAILED.remove(key);
                }
                if (session == null) {
                    startAsync(level, key, stack);
                } else {
                    tickSession(level, session);
                }
            } else {
                FINISHED.remove(key);
                FAILED.remove(key);
                if (session != null) {
                    stop(key);
                }
            }
        }
        for (PlaybackSession session : SESSIONS.values()) {
            ServerLevel level = server.getLevel(session.dimension);
            if (level != null) {
                updateListeners(level, session);
                sendAudio(level, session);
            }
        }
        tickBackpacks(server);
    }

    public static void stopAll() {
        for (GlobalPos key : Set.copyOf(SESSIONS.keySet())) {
            stop(key);
        }
        for (UUID storageUuid : Set.copyOf(BACKPACK_SESSIONS.keySet())) {
            stopPortable(storageUuid);
        }
        BACKPACK_STARTING.clear();
        FINISHED.clear();
        FAILED.clear();
    }

    /**
     * Sophisticated Backpacks のジュークボックス再生を開始する。
     */
    public static void startPortable(ServerLevel level, BlockPos pos, int entityId, UUID storageUuid, ItemStack stack, Runnable onFinished) {
        if (!MusicConfig.enabled()) {
            return;
        }
        stopPortable(storageUuid);
        int generation = BACKPACK_GENERATION.merge(storageUuid, 1, Integer::sum);
        if (!BACKPACK_STARTING.add(storageUuid)) {
            return;
        }
        NetworkMusicDiscData data = stack.get(ModDataComponents.NETWORK_MUSIC_DISC.get());
        if (data == null || !data.isBound()) {
            BACKPACK_STARTING.remove(storageUuid);
            notifyMissing(level, pos);
            return;
        }
        Optional<MusicTrack> track = MusicLibrary.get().get(data.trackId());
        if (track.isEmpty()) {
            BACKPACK_STARTING.remove(storageUuid);
            notifyMissing(level, pos);
            return;
        }
        DECODE_POOL.execute(() -> {
            try {
                byte[] bytes = Files.readAllBytes(MusicLibrary.get().trackPath(track.get()));
                DecodedAudio audio = AudioDecoder.decode(bytes);
                level.getServer().execute(() -> {
                    if (BACKPACK_GENERATION.getOrDefault(storageUuid, 0) != generation) {
                        return;
                    }
                    BACKPACK_STARTING.remove(storageUuid);
                    if (!SophisticatedBackpackMusicCompat.isStoragePlaying(level, storageUuid)) {
                        return;
                    }
                    PlaybackSession session = new PlaybackSession(
                            UUID.randomUUID(),
                            level.dimension(),
                            pos.immutable(),
                            track.get().id(),
                            audio,
                            storageUuid,
                            entityId,
                            onFinished
                    );
                    BACKPACK_SESSIONS.put(storageUuid, session);
                    UnifiedStorage.LOGGER.info(
                            "Started portable network disc playback storage {} track {} ({} Hz, {} ch)",
                            storageUuid,
                            track.get().id(),
                            audio.sampleRate(),
                            audio.channels()
                    );
                    updateListeners(level, session);
                });
            } catch (Exception exception) {
                BACKPACK_STARTING.remove(storageUuid);
                UnifiedStorage.LOGGER.warn("Failed to decode portable track {}", track.get().id(), exception);
                level.getServer().execute(() -> notifyMissing(level, pos));
            }
        });
    }

    public static void stopPortable(UUID storageUuid) {
        BACKPACK_STARTING.remove(storageUuid);
        PlaybackSession session = BACKPACK_SESSIONS.remove(storageUuid);
        if (session == null) {
            return;
        }
        MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        for (UUID listener : session.listeners) {
            ServerPlayer player = server.getPlayerList().getPlayer(listener);
            if (player != null) {
                PacketDistributor.sendToPlayer(player, new S2CPlaybackStopPayload(session.sessionId));
            }
        }
    }

    private static void tickBackpacks(MinecraftServer server) {
        for (UUID storageUuid : Set.copyOf(BACKPACK_SESSIONS.keySet())) {
            PlaybackSession session = BACKPACK_SESSIONS.get(storageUuid);
            if (session == null) {
                continue;
            }
            ServerLevel level = server.getLevel(session.dimension);
            if (level == null) {
                stopPortable(storageUuid);
                continue;
            }
            if (session.entityId >= 0) {
                Entity entity = level.getEntity(session.entityId);
                if (entity == null || !entity.isAlive()) {
                    stopPortable(storageUuid);
                    continue;
                }
                session.jukeboxPos = entity.blockPosition();
            }
            if (!SophisticatedBackpackMusicCompat.isStoragePlaying(level, storageUuid)) {
                stopPortable(storageUuid);
                continue;
            }
            tickSession(level, session);
            if (BACKPACK_SESSIONS.containsKey(storageUuid)) {
                updateListeners(level, session);
                sendAudio(level, session);
            }
        }
    }

    private static void startAsync(ServerLevel level, GlobalPos key, ItemStack stack) {
        if (!STARTING.add(key)) {
            return;
        }
        NetworkMusicDiscData data = stack.get(ModDataComponents.NETWORK_MUSIC_DISC.get());
        if (data == null || !data.isBound()) {
            STARTING.remove(key);
            notifyMissing(level, key.pos());
            return;
        }
        Optional<MusicTrack> track = MusicLibrary.get().get(data.trackId());
        if (track.isEmpty()) {
            STARTING.remove(key);
            notifyMissing(level, key.pos());
            return;
        }
        DECODE_POOL.execute(() -> {
            try {
                byte[] bytes = Files.readAllBytes(MusicLibrary.get().trackPath(track.get()));
                DecodedAudio audio = AudioDecoder.decode(bytes);
                level.getServer().execute(() -> {
                    STARTING.remove(key);
                    if (!level.isLoaded(key.pos())) {
                        return;
                    }
                    BlockEntity entity = level.getBlockEntity(key.pos());
                    if (!(entity instanceof JukeboxBlockEntity jukebox) || !isNetworkDisc(jukebox.getTheItem())) {
                        return;
                    }
                    if (SESSIONS.containsKey(key)) {
                        return;
                    }
                    PlaybackSession session = new PlaybackSession(UUID.randomUUID(), key.dimension(), key.pos(), track.get().id(), audio);
                    SESSIONS.put(key, session);
                    UnifiedStorage.LOGGER.info(
                            "Started network disc playback at {} track {} ({} Hz, {} ch, {} samples)",
                            key.pos(),
                            track.get().id(),
                            audio.sampleRate(),
                            audio.channels(),
                            audio.samples().length
                    );
                    updateListeners(level, session);
                });
            } catch (Exception exception) {
                STARTING.remove(key);
                FAILED.put(key, track.get().id());
                UnifiedStorage.LOGGER.warn("Failed to decode track {}", track.get().id(), exception);
                level.getServer().execute(() -> notifyMissing(level, key.pos()));
            }
        });
    }

    private static void tickSession(ServerLevel level, PlaybackSession session) {
        if (!session.playing) {
            return;
        }
        int advance = Math.max(1, session.audio.sampleRate() / 20) * session.audio.channels();
        session.sampleIndex = Math.min(session.totalSamples(), session.sampleIndex + advance);
        if (session.sampleIndex >= session.totalSamples()) {
            if (session.storageUuid != null) {
                Runnable callback = session.finishedCallback;
                stopPortable(session.storageUuid);
                if (callback != null) {
                    callback.run();
                }
                return;
            }
            GlobalPos key = GlobalPos.of(session.dimension, session.jukeboxPos);
            FINISHED.put(key, session.trackId);
            stop(key);
            BlockEntity entity = level.getBlockEntity(session.jukeboxPos);
            if (entity instanceof JukeboxBlockEntity jukebox) {
                jukebox.setChanged();
                level.levelEvent(1011, session.jukeboxPos, 0);
            }
        } else if (session.sequence % 20 == 0) {
            for (UUID listener : session.listeners) {
                ServerPlayer player = level.getServer().getPlayerList().getPlayer(listener);
                if (player != null) {
                    PacketDistributor.sendToPlayer(player, new S2CPlaybackSyncPayload(session.sessionId, session.sampleIndex));
                }
            }
        }
    }

    private static void updateListeners(ServerLevel level, PlaybackSession session) {
        int range = MusicConfig.PLAYBACK_RANGE.get();
        double rangeSq = (double) range * range;
        Set<UUID> now = new HashSet<>();
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(session.jukeboxPos.getX() + 0.5, session.jukeboxPos.getY() + 0.5, session.jukeboxPos.getZ() + 0.5) <= rangeSq) {
                now.add(player.getUUID());
                if (session.listeners.add(player.getUUID())) {
                    PacketDistributor.sendToPlayer(player, new S2CListenerJoinPayload(session.sessionId, player.getUUID()));
                    PacketDistributor.sendToPlayer(player, new S2CPlaybackStartPayload(
                            session.sessionId,
                            session.jukeboxPos,
                            session.entityId,
                            session.trackId,
                            session.audio.sampleRate(),
                            session.audio.channels(),
                            session.sampleIndex,
                            range
                    ));
                }
            }
        }
        Iterator<UUID> iterator = session.listeners.iterator();
        while (iterator.hasNext()) {
            UUID listener = iterator.next();
            if (!now.contains(listener)) {
                iterator.remove();
                ServerPlayer player = level.getServer().getPlayerList().getPlayer(listener);
                if (player != null) {
                    PacketDistributor.sendToPlayer(player, new S2CListenerLeavePayload(session.sessionId, player.getUUID()));
                    PacketDistributor.sendToPlayer(player, new S2CPlaybackStopPayload(session.sessionId));
                }
            }
        }
    }

    private static void sendAudio(ServerLevel level, PlaybackSession session) {
        if (!session.playing || session.listeners.isEmpty()) {
            return;
        }
        int samplesPerTick = Math.max(1, session.audio.sampleRate() / 20) * session.audio.channels();
        // 未送信分だけを送り、再生位置より約1秒先まで先読みする
        int from = session.sentSampleIndex;
        int to = Math.min(session.totalSamples(), Math.max(session.sampleIndex, 0) + samplesPerTick * 20);
        if (from >= to) {
            return;
        }
        byte[] pcm = toBytes(session.audio.samples(), from, to);
        int offset = 0;
        while (offset < pcm.length) {
            int len = Math.min(S2CAudioChunkPayload.MAX_PCM_BYTES, pcm.length - offset);
            byte[] slice = new byte[len];
            System.arraycopy(pcm, offset, slice, 0, len);
            S2CAudioChunkPayload payload = new S2CAudioChunkPayload(session.sessionId, session.sequence++, from + (offset / 2), slice);
            for (UUID listener : session.listeners) {
                ServerPlayer player = level.getServer().getPlayerList().getPlayer(listener);
                if (player != null) {
                    PacketDistributor.sendToPlayer(player, payload);
                }
            }
            offset += len;
        }
        session.sentSampleIndex = to;
    }

    private static void stop(GlobalPos key) {
        PlaybackSession session = SESSIONS.remove(key);
        STARTING.remove(key);
        if (session == null) {
            return;
        }
        MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        for (UUID listener : session.listeners) {
            ServerPlayer player = server.getPlayerList().getPlayer(listener);
            if (player != null) {
                PacketDistributor.sendToPlayer(player, new S2CPlaybackStopPayload(session.sessionId));
            }
        }
    }

    private static boolean isNetworkDisc(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.NETWORK_MUSIC_DISC.get());
    }

    private static UUID trackIdOf(ItemStack stack) {
        NetworkMusicDiscData data = stack.get(ModDataComponents.NETWORK_MUSIC_DISC.get());
        return data == null ? null : data.trackId();
    }

    private static void notifyMissing(ServerLevel level, BlockPos pos) {
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0) {
                player.displayClientMessage(Component.translatable("message.unifiedstorage.music.missing_track"), true);
            }
        }
    }

    private static byte[] toBytes(short[] samples, int from, int to) {
        byte[] bytes = new byte[(to - from) * 2];
        int index = 0;
        for (int i = from; i < to; i++) {
            short sample = samples[i];
            bytes[index++] = (byte) (sample & 0xFF);
            bytes[index++] = (byte) ((sample >> 8) & 0xFF);
        }
        return bytes;
    }
}
