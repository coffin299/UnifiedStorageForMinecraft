package com.coffin299.unifiedstorage.music.packet;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * 共有ライブラリの1ページ。
 */
public record S2CLibraryPagePayload(
        int page,
        int pageCount,
        boolean admin,
        boolean ffmpegAvailable,
        List<MusicTrackSummary> tracks
) implements CustomPacketPayload {
    public static final Type<S2CLibraryPagePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(UnifiedStorage.MOD_ID, "library_page")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, S2CLibraryPagePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.page);
                buf.writeVarInt(payload.pageCount);
                buf.writeBoolean(payload.admin);
                buf.writeBoolean(payload.ffmpegAvailable);
                buf.writeVarInt(payload.tracks.size());
                for (MusicTrackSummary track : payload.tracks) {
                    MusicTrackSummary.write(buf, track);
                }
            },
            buf -> {
                int page = buf.readVarInt();
                int pageCount = buf.readVarInt();
                boolean admin = buf.readBoolean();
                boolean ffmpeg = buf.readBoolean();
                int count = buf.readVarInt();
                List<MusicTrackSummary> tracks = new ArrayList<>(count);
                for (int i = 0; i < count; i++) {
                    tracks.add(MusicTrackSummary.read(buf));
                }
                return new S2CLibraryPagePayload(page, pageCount, admin, ffmpeg, tracks);
            }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
