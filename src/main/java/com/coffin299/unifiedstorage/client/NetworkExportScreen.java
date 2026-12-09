package com.coffin299.unifiedstorage.client;

import com.coffin299.unifiedstorage.menu.NetworkExportMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class NetworkExportScreen extends AbstractContainerScreen<NetworkExportMenu> {
    public NetworkExportScreen(NetworkExportMenu menu, Inventory inventory, Component title) { super(menu, inventory, title); this.imageWidth=194; this.imageHeight=166; this.inventoryLabelY=72; }
    @Override protected void renderBg(GuiGraphics graphics,float partialTick,int mouseX,int mouseY) {
        graphics.fill(leftPos,topPos,leftPos+imageWidth,topPos+imageHeight,0xFFC6C6C6);
        graphics.fill(leftPos+4,topPos+4,leftPos+imageWidth-4,topPos+imageHeight-4,0xFF8B8B8B);
        for(int i=0;i<5;i++) graphics.fill(leftPos+34+i*22,topPos+30,leftPos+52+i*22,topPos+48,0xFF373737);
        graphics.drawString(font,Component.translatable("gui.unifiedstorage.export_targets"),leftPos+8,topPos+10,0xFFFFFF,false);
        graphics.drawString(font,Component.translatable("container.inventory"),leftPos+8,topPos+72,0xFFFFFF,false);
    }
    @Override public void render(GuiGraphics graphics,int mouseX,int mouseY,float partialTick) { super.render(graphics,mouseX,mouseY,partialTick); renderTooltip(graphics,mouseX,mouseY); }
}
