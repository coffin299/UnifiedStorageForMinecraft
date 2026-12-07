package com.coffin299.unifiedstorage.music.packet;

import com.coffin299.unifiedstorage.music.MusicAccess;
import com.coffin299.unifiedstorage.music.MusicConfig;
import com.coffin299.unifiedstorage.music.MusicLibrary;
import com.coffin299.unifiedstorage.music.MusicTrack;
import com.coffin299.unifiedstorage.music.audio.FfmpegSupport;
import com.coffin299.unifiedstorage.music.upload.UploadManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * 音楽 C2S 処理。既存 ServerPayloadHandler とは分離する。
 */
public final class MusicServerHandler {
    public static final int PAGE_SIZE = 4;

    private MusicServerHandler() {
    }

    public static void handleStart(C2SUploadStartPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> withPlayer(context, player -> UploadManager.start(player, payload)));
    }

    public static void handleChunk(C2SUploadChunkPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> withPlayer(context, player -> UploadManager.chunk(player, payload)));
    }

    public static void handleFinish(C2SUploadFinishPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> withPlayer(context, player -> UploadManager.finish(player, payload)));
    }

    public static void handleCancel(C2SUploadCancelPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> withPlayer(context, player -> UploadManager.cancel(player, payload.uploadId())));
    }

    public static void handleLibrary(C2SLibraryQueryPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> withPlayer(context, player -> {
            if (!MusicAccess.canUseOpenMenu(player, payload.pos())) {
                return;
            }
            sendLibrary(player, payload.titleQuery(), payload.artistQuery(), payload.page());
        }));
    }

    public static void handleDisc(C2SDiscCreatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> withPlayer(context, player -> {
            if (!MusicAccess.canUseOpenMenu(player, payload.pos())) {
                return;
            }
            MusicLibrary.get().get(payload.trackId()).ifPresent(track -> UploadManager.giveDisc(player, track));
        }));
    }

    public static void handleDelete(C2STrackDeletePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> withPlayer(context, player -> {
            if (!MusicAccess.canUseOpenMenu(player, payload.pos())) {
                return;
            }
            if (!MusicAccess.isAdmin(player)) {
                player.displayClientMessage(Component.translatable("message.unifiedstorage.music.delete_denied"), true);
                return;
            }
            MusicLibrary.get().remove(payload.trackId());
            // 削除結果を GUI へ返す
            sendLibrary(player, "", "", 0);
        }));
    }

    public static void handleEdit(C2STrackEditPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> withPlayer(context, player -> {
            if (!MusicAccess.canUseOpenMenu(player, payload.pos())) {
                return;
            }
            String title = sanitize(payload.title(), 64);
            String artist = sanitize(payload.artist(), 64);
            String fileName = sanitizeFileName(payload.originalFileName());
            if (title.isEmpty()) {
                player.displayClientMessage(Component.translatable("message.unifiedstorage.music.edit_invalid"), true);
                return;
            }
            MusicLibrary.get().updateMetadata(payload.trackId(), title, artist, fileName);
            sendLibrary(player, payload.titleQuery(), payload.artistQuery(), payload.page());
        }));
    }

    private static String sanitize(String value, int max) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        return trimmed.length() > max ? trimmed.substring(0, max) : trimmed;
    }

    private static String sanitizeFileName(String value) {
        String cleaned = sanitize(value, 128).replace('\\', '_').replace('/', '_').replace("..", "_");
        return cleaned;
    }

    public static void sendLibrary(ServerPlayer player, String title, String artist, int page) {
        MusicLibrary library = MusicLibrary.get();
        int pageCount = library.pageCount(title, artist, PAGE_SIZE);
        int safePage = Math.max(0, Math.min(page, pageCount - 1));
        List<MusicTrackSummary> summaries = new ArrayList<>();
        for (MusicTrack track : library.search(title, artist, safePage, PAGE_SIZE)) {
            summaries.add(MusicTrackSummary.from(track));
        }
        PacketDistributor.sendToPlayer(player, new S2CLibraryPagePayload(
                safePage,
                pageCount,
                MusicAccess.isAdmin(player),
                FfmpegSupport.available(),
                summaries
        ));
    }

    private static void withPlayer(IPayloadContext context, java.util.function.Consumer<ServerPlayer> action) {
        Player player = context.player();
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (!MusicConfig.enabled()) {
            serverPlayer.displayClientMessage(Component.translatable("message.unifiedstorage.music.disabled"), true);
            return;
        }
        action.accept(serverPlayer);
    }
}
