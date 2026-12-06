package com.coffin299.unifiedstorage.client;

import com.coffin299.unifiedstorage.menu.StorageTerminalMenu;
import com.coffin299.unifiedstorage.networkpacket.C2STerminalPayload;
import com.coffin299.unifiedstorage.networkpacket.S2CTerminalSyncPayload;
import com.coffin299.unifiedstorage.networkpacket.SortMode;
import com.coffin299.unifiedstorage.networkpacket.TerminalAction;
import com.coffin299.unifiedstorage.networkpacket.ViewFilter;
import com.coffin299.unifiedstorage.storage.ItemStackKey;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Storage Terminal のメイン画面。
 */
public class StorageTerminalScreen extends AbstractContainerScreen<StorageTerminalMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            "unifiedstorage",
            "textures/gui/terminal.png"
    );
    private EditBox search;
    private int tab;

    public StorageTerminalScreen(StorageTerminalMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.inventoryLabelY = 128;
    }

    @Override
    protected void init() {
        super.init();
        this.search = new EditBox(this.font, this.leftPos + 8, this.topPos + 16, 100, 12, Component.translatable("gui.unifiedstorage.search"));
        this.search.setResponder(value -> send(TerminalAction.SET_SEARCH, 0, 0, value, null));
        this.addRenderableWidget(this.search);
        this.addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.sort"), b ->
                send(TerminalAction.SET_SORT, 0, currentSort().next().ordinal(), "", null)
        ).bounds(this.leftPos + 110, this.topPos + 14, 28, 14).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.filter"), b ->
                send(TerminalAction.SET_VIEW_FILTER, 0, currentFilter().next().ordinal(), "", null)
        ).bounds(this.leftPos + 140, this.topPos + 14, 28, 14).build());
        this.addRenderableWidget(Button.builder(Component.literal("<"), b ->
                send(TerminalAction.SET_PAGE, 0, Math.max(0, currentPage() - 1), "", null)
        ).bounds(this.leftPos + 8, this.topPos + 112, 16, 12).build());
        this.addRenderableWidget(Button.builder(Component.literal(">"), b ->
                send(TerminalAction.SET_PAGE, 0, currentPage() + 1, "", null)
        ).bounds(this.leftPos + 152, this.topPos + 112, 16, 12).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.tab.storage"), b -> this.tab = 1)
                .bounds(this.leftPos + 8, this.topPos + 2, 50, 12).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.tab.network"), b -> this.tab = 2)
                .bounds(this.leftPos + 60, this.topPos + 2, 50, 12).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.tab.items"), b -> this.tab = 0)
                .bounds(this.leftPos + 112, this.topPos + 2, 56, 12).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.craft"), b ->
                send(TerminalAction.OPEN_CRAFT, 0, 0, "", null)
        ).bounds(this.leftPos + 110, this.topPos + 112, 40, 12).build());
        send(TerminalAction.REQUEST_SYNC, 0, 0, "", null);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        S2CTerminalSyncPayload sync = ClientTerminalState.last();
        if (sync == null) {
            return;
        }
        graphics.drawString(this.font, sync.networkName(), this.leftPos + 8, this.topPos + 30, 0xE0E0E0, false);
        graphics.drawString(
                this.font,
                Component.translatable("gui.unifiedstorage.counts", sync.storageCount(), sync.itemCount()),
                this.leftPos + 8,
                this.topPos + 102,
                0xA0A0A0,
                false
        );
        if (this.tab == 0) {
            renderItems(graphics, sync, mouseX, mouseY);
        } else if (this.tab == 1) {
            renderStorages(graphics, sync);
        } else {
            renderNetwork(graphics, sync);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private void renderItems(GuiGraphics graphics, S2CTerminalSyncPayload sync, int mouseX, int mouseY) {
        for (int i = 0; i < sync.entries().size(); i++) {
            int x = this.leftPos + 8 + (i % 9) * 18;
            int y = this.topPos + 40 + (i / 9) * 18;
            S2CTerminalSyncPayload.SyncedEntry entry = sync.entries().get(i);
            ItemStack stack = entry.key().toStack((int) Math.min(Integer.MAX_VALUE, entry.count()));
            graphics.renderItem(stack, x, y);
            graphics.renderItemDecorations(this.font, stack, x, y, String.valueOf(entry.count()));
            if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
                graphics.renderTooltip(this.font, stack, mouseX, mouseY);
            }
        }
    }

    private void renderStorages(GuiGraphics graphics, S2CTerminalSyncPayload sync) {
        int y = this.topPos + 40;
        for (int i = 0; i < sync.storages().size() && i < 6; i++) {
            S2CTerminalSyncPayload.SyncedStorage storage = sync.storages().get(i);
            String line = storage.dimension + " " + storage.pos.toShortString() + " P" + storage.priority + " " + storage.status;
            graphics.drawString(this.font, line, this.leftPos + 8, y, 0xFFFFFF, false);
            y += 10;
        }
    }

    private void renderNetwork(GuiGraphics graphics, S2CTerminalSyncPayload sync) {
        graphics.drawString(this.font, "Owner: " + sync.ownerName(), this.leftPos + 8, this.topPos + 40, 0xFFFFFF, false);
        graphics.drawString(this.font, "Public: " + sync.publiclyAccessible(), this.leftPos + 8, this.topPos + 50, 0xFFFFFF, false);
        graphics.drawString(this.font, "Loaded: " + sync.stats().loadedStorages + "/" + sync.stats().registeredStorages, this.leftPos + 8, this.topPos + 60, 0xFFFFFF, false);
        graphics.drawString(this.font, "Items: " + sync.stats().totalItems, this.leftPos + 8, this.topPos + 70, 0xFFFFFF, false);
        graphics.drawString(this.font, "Slots: " + sync.stats().usedSlots + "/" + sync.stats().totalSlots, this.leftPos + 8, this.topPos + 80, 0xFFFFFF, false);
        graphics.drawString(this.font, "Links: " + sync.connections().size(), this.leftPos + 8, this.topPos + 90, 0xFFFFFF, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.tab == 0) {
            S2CTerminalSyncPayload sync = ClientTerminalState.last();
            if (sync != null) {
                for (int i = 0; i < sync.entries().size(); i++) {
                    int x = this.leftPos + 8 + (i % 9) * 18;
                    int y = this.topPos + 40 + (i / 9) * 18;
                    if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
                        ItemStackKey key = sync.entries().get(i).key();
                        boolean shift = hasShiftDown();
                        if (button == 1) {
                            send(TerminalAction.EXTRACT_ONE, i, 0, "", key);
                        } else if (shift) {
                            send(TerminalAction.EXTRACT_ALL, i, 0, "", key);
                        } else {
                            send(TerminalAction.EXTRACT_STACK, i, 0, "", key);
                        }
                        return true;
                    }
                }
            }
        } else if (this.tab == 1) {
            S2CTerminalSyncPayload sync = ClientTerminalState.last();
            if (sync != null) {
                int y = this.topPos + 40;
                for (int i = 0; i < sync.storages().size() && i < 6; i++) {
                    if (mouseY >= y && mouseY < y + 10) {
                        S2CTerminalSyncPayload.SyncedStorage storage = sync.storages().get(i);
                        String key = storage.dimension + "@" + storage.pos.getX() + "," + storage.pos.getY() + "," + storage.pos.getZ();
                        if (button == 1) {
                            send(TerminalAction.UNLINK_STORAGE, i, 0, key, null);
                        } else {
                            send(TerminalAction.SET_PRIORITY, i, storage.priority + 1, key, null);
                        }
                        return true;
                    }
                    y += 10;
                }
            }
        } else if (this.tab == 2) {
            if (mouseY >= this.topPos + 50 && mouseY < this.topPos + 60) {
                send(TerminalAction.TOGGLE_PUBLIC, 0, 0, "", null);
                return true;
            }
            if (mouseY >= this.topPos + 90 && mouseY < this.topPos + 100) {
                send(TerminalAction.DISCONNECT, 0, 0, "", null);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.search.isFocused() && keyCode != GLFW.GLFW_KEY_ESCAPE) {
            return this.search.keyPressed(keyCode, scanCode, modifiers);
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void send(TerminalAction action, int index, int value, String text, ItemStackKey key) {
        PacketDistributor.sendToServer(new C2STerminalPayload(
                action,
                this.menu.networkId(),
                this.menu.pos(),
                index,
                value,
                text,
                key,
                null
        ));
    }

    private int currentPage() {
        S2CTerminalSyncPayload sync = ClientTerminalState.last();
        return sync == null ? 0 : sync.page();
    }

    private SortMode currentSort() {
        return SortMode.NAME_ASC;
    }

    private ViewFilter currentFilter() {
        return ViewFilter.ALL;
    }
}
