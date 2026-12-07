package com.coffin299.unifiedstorage.client;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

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

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onKeyPressed(ScreenEvent.KeyPressed.Pre event) {
        Screen screen = event.getScreen();
        // ストレージと音楽の入力中だけ、閉じるキーを画面へ渡さない
        if (!(screen instanceof StorageTerminalScreen) && !(screen instanceof UnifiedChestMusicScreen)) {
            return;
        }
        if (!(screen.getFocused() instanceof EditBox box) || !box.canConsumeInput()) {
            return;
        }
        if (event.getKeyCode() == GLFW.GLFW_KEY_ESCAPE) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        // インベントリキー(既定は E)だけ画面処理を止める
        if (minecraft.options.keyInventory.matches(event.getKeyCode(), event.getScanCode())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        // JEI などが右余白のクリックを奪う前にバーを掴む
        if (event.getScreen() instanceof StorageTerminalScreen screen
                && screen.beginScrollbarDrag(event.getMouseX(), event.getMouseY(), event.getButton())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMouseDragged(ScreenEvent.MouseDragged.Pre event) {
        // 掴んだバーは画面のドラッグ処理より先に動かす
        if (event.getScreen() instanceof StorageTerminalScreen screen && screen.dragScrollbar(event.getMouseY())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMouseReleased(ScreenEvent.MouseButtonReleased.Pre event) {
        // 離した時点でバー操作を終える
        if (event.getScreen() instanceof StorageTerminalScreen screen && screen.endScrollbarDrag()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientNetworkOverlay.clear();
    }
}
