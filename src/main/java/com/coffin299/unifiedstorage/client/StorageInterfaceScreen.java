package com.coffin299.unifiedstorage.client;

import com.coffin299.unifiedstorage.blockentity.StorageInterfaceBlockEntity;
import com.coffin299.unifiedstorage.menu.StorageInterfaceMenu;
import com.coffin299.unifiedstorage.networkpacket.C2STerminalPayload;
import com.coffin299.unifiedstorage.networkpacket.TerminalAction;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Interface 設定画面。
 */
public class StorageInterfaceScreen extends AbstractContainerScreen<StorageInterfaceMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            "unifiedstorage",
            "textures/gui/interface.png"
    );

    public StorageInterfaceScreen(StorageInterfaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.inventoryLabelY = 72;
    }

    @Override
    protected void init() {
        super.init();
        this.addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.redstone"), b -> send("redstone", 0))
                .bounds(this.leftPos + 8, this.topPos + 56, 50, 14).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.mode"), b -> send("mode", 0))
                .bounds(this.leftPos + 60, this.topPos + 56, 50, 14).build());
        this.addRenderableWidget(Button.builder(Component.literal("Spd+"), b -> send("speed", speed() + 1))
                .bounds(this.leftPos + 112, this.topPos + 56, 28, 14).build());
        this.addRenderableWidget(Button.builder(Component.literal("Amt+"), b -> send("amount", amount() + 1))
                .bounds(this.leftPos + 142, this.topPos + 56, 26, 14).build());
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        StorageInterfaceBlockEntity be = this.menu.blockEntity();
        if (be != null) {
            graphics.drawString(this.font, be.redstoneMode().name() + " " + be.mode().name(), this.leftPos + 8, this.topPos + 18, 0xFFFFFF, false);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private int speed() {
        return this.menu.blockEntity() == null ? 8 : this.menu.blockEntity().speed();
    }

    private int amount() {
        return this.menu.blockEntity() == null ? 8 : this.menu.blockEntity().extractAmount();
    }

    private void send(String text, int value) {
        PacketDistributor.sendToServer(new C2STerminalPayload(
                TerminalAction.SET_INTERFACE,
                this.menu.networkId(),
                this.menu.pos(),
                0,
                value,
                text,
                null,
                null
        ));
    }
}
