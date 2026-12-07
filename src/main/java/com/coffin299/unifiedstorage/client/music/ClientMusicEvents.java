package com.coffin299.unifiedstorage.client.music;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * アップロード分割送信をクライアント tick で進める。
 */
@EventBusSubscriber(modid = UnifiedStorage.MOD_ID, value = Dist.CLIENT)
public final class ClientMusicEvents {
    private ClientMusicEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ClientUpload.tick();
    }
}
