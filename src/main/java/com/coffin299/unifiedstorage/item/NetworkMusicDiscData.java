package com.coffin299.unifiedstorage.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.UUID;

/**
 * Network Music Disc が参照する音源情報。音声本体は持たない。
 */
public record NetworkMusicDiscData(
        UUID trackId,
        String title,
        String artist,
        float durationSeconds
) {
    public static final NetworkMusicDiscData EMPTY = new NetworkMusicDiscData(
            new UUID(0L, 0L),
            "",
            "",
            0.0F
    );

    public static final Codec<NetworkMusicDiscData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("trackId").forGetter(NetworkMusicDiscData::trackId),
            Codec.STRING.fieldOf("title").forGetter(NetworkMusicDiscData::title),
            Codec.STRING.fieldOf("artist").forGetter(NetworkMusicDiscData::artist),
            Codec.FLOAT.fieldOf("durationSeconds").forGetter(NetworkMusicDiscData::durationSeconds)
    ).apply(instance, NetworkMusicDiscData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, NetworkMusicDiscData> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            NetworkMusicDiscData::trackId,
            ByteBufCodecs.STRING_UTF8,
            NetworkMusicDiscData::title,
            ByteBufCodecs.STRING_UTF8,
            NetworkMusicDiscData::artist,
            ByteBufCodecs.FLOAT,
            NetworkMusicDiscData::durationSeconds,
            NetworkMusicDiscData::new
    );

    public boolean isBound() {
        return this.trackId.getMostSignificantBits() != 0L || this.trackId.getLeastSignificantBits() != 0L;
    }
}
