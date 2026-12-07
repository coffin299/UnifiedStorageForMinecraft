package com.coffin299.unifiedstorage.client;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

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
    public static void onRenderGui(RenderGuiEvent.Post event) {
        // Linker 照準中だけ所属 HUD を重ねる
        LinkerLookHud.render(event.getGuiGraphics());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        // JEI の後描画より後に説明を重ねる
        if (event.getScreen() instanceof StorageTerminalScreen screen) {
            screen.renderFrontTooltip(event.getGuiGraphics(), event.getMouseX(), event.getMouseY());
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientNetworkOverlay.clear();
    }
}
