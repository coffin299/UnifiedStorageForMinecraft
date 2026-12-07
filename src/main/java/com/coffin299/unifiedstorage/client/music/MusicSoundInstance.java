package com.coffin299.unifiedstorage.client.music;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

import java.util.concurrent.CompletableFuture;

/**
 * バニラジュークボックスと同じ減衰で PCM を再生する。
 */
public class MusicSoundInstance extends AbstractTickableSoundInstance {
    private final PcmAudioStream stream;
    private final BlockPos pos;
    // 背負ったバックパック再生ではエンティティへ追従する
    private final int entityId;

    public MusicSoundInstance(BlockPos pos, PcmAudioStream stream) {
        this(pos, -1, stream);
    }

    public MusicSoundInstance(BlockPos pos, int entityId, PcmAudioStream stream) {
        super(
                SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("unifiedstorage", "network_disc_silent")),
                SoundSource.RECORDS,
                RandomSource.create()
        );
        this.pos = pos;
        this.entityId = entityId;
        this.stream = stream;
        this.volume = 4.0F;
        this.pitch = 1.0F;
        this.looping = false;
        this.attenuation = SoundInstance.Attenuation.LINEAR;
        this.x = pos.getX() + 0.5;
        this.y = pos.getY() + 0.5;
        this.z = pos.getZ() + 0.5;
        this.relative = false;
    }

    @Override
    public boolean canStartSilent() {
        // レコード音量が一時的に 0 でもストリームを開始する
        return true;
    }

    @Override
    public void tick() {
        if (this.entityId >= 0 && Minecraft.getInstance().level != null) {
            Entity entity = Minecraft.getInstance().level.getEntity(this.entityId);
            if (entity != null) {
                // 移動中のバックパック位置へ音源を合わせる
                this.x = entity.getX();
                this.y = entity.getY() + entity.getBbHeight() * 0.5D;
                this.z = entity.getZ();
                return;
            }
        }
        this.x = this.pos.getX() + 0.5;
        this.y = this.pos.getY() + 0.5;
        this.z = this.pos.getZ() + 0.5;
    }

    @Override
    public CompletableFuture<AudioStream> getStream(SoundBufferLibrary soundBuffers, Sound sound, boolean looping) {
        return CompletableFuture.completedFuture(this.stream);
    }

    public PcmAudioStream stream() {
        return this.stream;
    }
}
