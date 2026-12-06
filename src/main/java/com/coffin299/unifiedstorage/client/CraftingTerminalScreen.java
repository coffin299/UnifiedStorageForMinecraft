package com.coffin299.unifiedstorage.client;

import com.coffin299.unifiedstorage.crafting.CraftingPattern;
import com.coffin299.unifiedstorage.menu.CraftingTerminalMenu;
import com.coffin299.unifiedstorage.networkpacket.C2STerminalPayload;
import com.coffin299.unifiedstorage.networkpacket.S2CTerminalSyncPayload;
import com.coffin299.unifiedstorage.networkpacket.TerminalAction;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Crafting Terminal 画面。
 */
public class CraftingTerminalScreen extends AbstractContainerScreen<CraftingTerminalMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            "unifiedstorage",
            "textures/gui/crafting.png"
    );

    public CraftingTerminalScreen(CraftingTerminalMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.inventoryLabelY = 128;
    }

    @Override
    protected void init() {
        super.init();
        this.addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.save_pattern"), b ->
                send(TerminalAction.SAVE_PATTERN, 0)
        ).bounds(this.leftPos + 8, this.topPos + 100, 70, 14).build());
        send(TerminalAction.REQUEST_SYNC, 0);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        S2CTerminalSyncPayload sync = ClientTerminalState.last();
        if (sync != null) {
            int y = this.topPos + 72;
            for (int i = 0; i < sync.patterns().size() && i < 3; i++) {
                CraftingPattern pattern = sync.patterns().get(i);
                graphics.drawString(this.font, pattern.name(), this.leftPos + 90, y, 0xFFFFFF, false);
                y += 10;
            }
            ItemStack result = this.menu.getSlot(0).getItem();
            if (result.isEmpty()) {
                graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.missing"), this.leftPos + 90, this.topPos + 36, 0xFF5555, false);
            }
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        S2CTerminalSyncPayload sync = ClientTerminalState.last();
        if (sync != null) {
            int y = this.topPos + 72;
            for (int i = 0; i < sync.patterns().size() && i < 3; i++) {
                if (mouseY >= y && mouseY < y + 10 && mouseX >= this.leftPos + 90) {
                    if (button == 1) {
                        send(TerminalAction.DELETE_PATTERN, i);
                    } else {
                        send(TerminalAction.CRAFT_PATTERN, i);
                    }
                    return true;
                }
                y += 10;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void send(TerminalAction action, int index) {
        PacketDistributor.sendToServer(new C2STerminalPayload(
                action,
                this.menu.networkId(),
                this.menu.pos(),
                index,
                0,
                "",
                null,
                null
        ));
    }
}
