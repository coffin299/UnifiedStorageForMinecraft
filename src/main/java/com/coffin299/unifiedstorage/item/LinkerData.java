package com.coffin299.unifiedstorage.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;
import java.util.UUID;

/**
 * Linker が保持する選択状態。
 */
public record LinkerData(
        Optional<UUID> networkId,
        Optional<ResourceLocation> dimension,
        boolean selected,
        Optional<String> side,
        Optional<UUID> owner
) {
    public static final LinkerData EMPTY = new LinkerData(
            Optional.empty(),
            Optional.empty(),
            false,
            Optional.empty(),
            Optional.empty()
    );

    public static final Codec<LinkerData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.optionalFieldOf("networkId").forGetter(LinkerData::networkId),
            ResourceLocation.CODEC.optionalFieldOf("dimension").forGetter(LinkerData::dimension),
            Codec.BOOL.optionalFieldOf("selected", false).forGetter(LinkerData::selected),
            Codec.STRING.optionalFieldOf("side").forGetter(LinkerData::side),
            UUIDUtil.CODEC.optionalFieldOf("owner").forGetter(LinkerData::owner)
    ).apply(instance, LinkerData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, LinkerData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC),
            LinkerData::networkId,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC),
            LinkerData::dimension,
            ByteBufCodecs.BOOL,
            LinkerData::selected,
            ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8),
            LinkerData::side,
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC),
            LinkerData::owner,
            LinkerData::new
    );

    public LinkerData withSelection(UUID id, ResourceLocation dim, UUID ownerId) {
        return new LinkerData(Optional.of(id), Optional.of(dim), true, this.side, Optional.of(ownerId));
    }

    public LinkerData withSide(String face) {
        return new LinkerData(this.networkId, this.dimension, this.selected, Optional.ofNullable(face), this.owner);
    }
}
