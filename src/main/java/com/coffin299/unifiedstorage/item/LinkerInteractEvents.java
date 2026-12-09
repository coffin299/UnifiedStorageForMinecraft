package com.coffin299.unifiedstorage.item;

import com.coffin299.unifiedstorage.UnifiedStorage;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.world.entity.player.Player;

/**
 * Linker 所持時はチェスト開封より先にブロック操作を止める。
 */
@EventBusSubscriber(modid = UnifiedStorage.MOD_ID)
public final class LinkerInteractEvents {
    private LinkerInteractEvents() {
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        // Main-hand block use may open a GUI before the off-hand Linker gets its use callback.
        Player player = event.getEntity();
        boolean linkerInEitherHand = player.getMainHandItem().getItem() instanceof StorageLinkerItem
                || player.getOffhandItem().getItem() instanceof StorageLinkerItem;
        if (!linkerInEitherHand) {
            return;
        }
        // チェストや Controller の GUI 開封を抑止し、Item.useOn へ渡す
        event.setUseBlock(TriState.FALSE);
    }
}
