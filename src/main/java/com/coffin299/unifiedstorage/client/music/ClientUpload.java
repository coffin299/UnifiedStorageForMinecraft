package com.coffin299.unifiedstorage.client.music;

import com.coffin299.unifiedstorage.music.Checksums;
import com.coffin299.unifiedstorage.music.audio.AudioFormatKind;
import com.coffin299.unifiedstorage.music.audio.AudioProbe;
import com.coffin299.unifiedstorage.music.packet.C2SUploadCancelPayload;
import com.coffin299.unifiedstorage.music.packet.C2SUploadChunkPayload;
import com.coffin299.unifiedstorage.music.packet.C2SUploadFinishPayload;
import com.coffin299.unifiedstorage.music.packet.C2SUploadStartPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * OS ファイル選択と非同期アップロード送信。
 */
public final class ClientUpload {
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "unifiedstorage-music-upload");
        thread.setDaemon(true);
        return thread;
    });
    private static Path selected;
    private static byte[] data;
    private static String format = "";
    private static UUID uploadId;
    private static int nextIndex;
    private static boolean sending;
    private static BlockPos pos;

    private ClientUpload() {
    }

    public static void chooseFile() {
        IO.execute(() -> {
            String path;
            try (MemoryStack stack = MemoryStack.stackPush()) {
                PointerBuffer filters = stack.mallocPointer(3);
                filters.put(stack.UTF8("*.mp3"));
                filters.put(stack.UTF8("*.ogg"));
                filters.put(stack.UTF8("*.opus"));
                filters.flip();
                path = TinyFileDialogs.tinyfd_openFileDialog("Select audio", "", filters, "Audio files", false);
            }
            if (path == null) {
                return;
            }
            try {
                Path file = Path.of(path);
                byte[] bytes = Files.readAllBytes(file);
                AudioFormatKind kind = AudioProbe.detect(bytes);
                Minecraft.getInstance().execute(() -> {
                    selected = file;
                    data = bytes;
                    format = kind.name();
                });
            } catch (Exception ignored) {
            }
        });
    }

    public static void start(BlockPos blockPos, String title, String artist) {
        if (data == null || sending) {
            return;
        }
        pos = blockPos;
        uploadId = UUID.randomUUID();
        nextIndex = 0;
        sending = true;
        String checksum = Checksums.sha256(data);
        String fileName = selected == null ? "audio" : selected.getFileName().toString();
        PacketDistributor.sendToServer(new C2SUploadStartPayload(uploadId, pos, fileName, data.length, checksum, title, artist));
    }

    public static void tick() {
        if (!sending || data == null || uploadId == null) {
            return;
        }
        int sent = 0;
        while (sending && sent < 4) {
            int offset = nextIndex * C2SUploadChunkPayload.MAX_CHUNK_BYTES;
            if (offset >= data.length) {
                PacketDistributor.sendToServer(new C2SUploadFinishPayload(uploadId, Checksums.sha256(data)));
                sending = false;
                // サーバー変換中であることを GUI に出す
                ClientMusicState.setConverting(true);
                return;
            }
            int len = Math.min(C2SUploadChunkPayload.MAX_CHUNK_BYTES, data.length - offset);
            byte[] chunk = new byte[len];
            System.arraycopy(data, offset, chunk, 0, len);
            PacketDistributor.sendToServer(new C2SUploadChunkPayload(uploadId, nextIndex, chunk));
            nextIndex++;
            sent++;
        }
    }

    public static void cancel() {
        if (uploadId != null) {
            PacketDistributor.sendToServer(new C2SUploadCancelPayload(uploadId));
        }
        sending = false;
        ClientMusicState.setConverting(false);
    }

    public static String selectedName() {
        return selected == null ? "" : selected.getFileName().toString();
    }

    public static String format() {
        return format;
    }

    public static int size() {
        return data == null ? 0 : data.length;
    }

    public static boolean sending() {
        return sending;
    }
}
