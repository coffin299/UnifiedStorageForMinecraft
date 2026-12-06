package com.coffin299.unifiedstorage.client;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * ワールド描画とログアウト時のオーバーレイ処理。
 */
@EventBusSubscriber(modid = UnifiedStorage.MOD_ID, value = Dist.CLIENT)
public final class ClientOverlayEvents {
    private ClientOverlayEvents() {
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        NetworkOverlayRenderer.render(event);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientNetworkOverlay.clear();
    }
}
