package com.coffin299.unifiedstorage.client;

import com.coffin299.unifiedstorage.crafting.CraftingPattern;
import com.coffin299.unifiedstorage.menu.StorageTerminalMenu;
import com.coffin299.unifiedstorage.network.NetworkColor;
import com.coffin299.unifiedstorage.networkpacket.C2STerminalPayload;
import com.coffin299.unifiedstorage.networkpacket.S2CTerminalSyncPayload;
import com.coffin299.unifiedstorage.networkpacket.SortMode;
import com.coffin299.unifiedstorage.networkpacket.TerminalAction;
import com.coffin299.unifiedstorage.networkpacket.ViewFilter;
import com.coffin299.unifiedstorage.storage.ItemSearch;
import com.coffin299.unifiedstorage.storage.ItemStackKey;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Controller 統合 GUI。一覧はスクロール表示。
 */
public class StorageTerminalScreen extends AbstractContainerScreen<StorageTerminalMenu> {
    private EditBox search;
    private EditBox nameBox;
    private Button renameButton;
    private EditBox colorBox;
    private Button applyColorButton;
    private Button sortButton;
    private Button filterButton;
    private Button savePatternButton;
    // 倉庫タブ用のローカルスクロール行
    private int storageScroll;
    // 検索後の一覧スクロール行
    private int itemPage;
    // 初回表示だけ一覧タブへ戻す
    private boolean opened;
    // 右のスクロールバーを掴んでいるか
    private boolean draggingScrollbar;
    // ドラッグ中に見せる一覧位置
    private int previewPage = -1;
    // ボタン表示用の現在ソートと表示切替
    private SortMode sortMode = SortMode.NAME_ASC;
    private ViewFilter viewFilter = ViewFilter.ALL;
    // ネットワーク色の見本
    private static final int[] COLOR_PRESETS = {
            0xE05050, 0xE09040, 0xE0D050, 0x80D050,
            0x40C070, 0x40C0C0, 0x4090E0, 0x7050E0,
            0xC050C0, 0xE070A0, 0xE8E8E8, 0x808890
    };

    public StorageTerminalScreen(StorageTerminalMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = ControllerGuiLayout.WIDTH;
        ControllerGuiLayout.setRows(ClientTerminalState.rows());
        this.imageHeight = ControllerGuiLayout.height();
        this.inventoryLabelX = ControllerGuiLayout.INV_X;
        this.inventoryLabelY = ControllerGuiLayout.invY() - 12;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // タイトルとインベントリ見出しはタブや件数表示と重なるので描かない
    }

    @Override
    protected void init() {
        ControllerGuiLayout.setScreenHeight(this.height);
        if (!this.opened) {
            // 初回は一覧タブの高さで枠を合わせる
            ClientTerminalState.setTab(0);
        }
        applyRowLimit();
        // 段数とタブに合わせて高さを決めてから中央寄せする
        this.imageHeight = ControllerGuiLayout.height();
        super.init();
        placeGui();
        this.menu.relayout();
        this.inventoryLabelY = ControllerGuiLayout.invY() - 12;
        String previousSearch = this.search == null ? "" : this.search.getValue();
        this.search = new EditBox(this.font, this.leftPos + 8, this.topPos + 20, 88, 14, Component.translatable("gui.unifiedstorage.search"));
        this.search.setHint(Component.translatable("gui.unifiedstorage.search"));
        this.search.setMaxLength(64);
        this.search.setResponder(value -> {
            // 検索語が変わったら先頭行へ戻し、画面側で絞り込む
            this.itemPage = 0;
            this.previewPage = -1;
            send(TerminalAction.SET_SEARCH, 0, 0, value, null);
        });
        this.addRenderableWidget(this.search);
        this.sortButton = this.addRenderableWidget(Button.builder(sortLabel(), b -> {
            this.sortMode = this.sortMode.next();
            b.setMessage(sortLabel());
            send(TerminalAction.SET_SORT, 0, this.sortMode.ordinal(), "", null);
        }).bounds(this.leftPos + 100, this.topPos + 18, 54, 16).build());
        this.filterButton = this.addRenderableWidget(Button.builder(filterLabel(), b -> {
            this.viewFilter = this.viewFilter.next();
            b.setMessage(filterLabel());
            send(TerminalAction.SET_VIEW_FILTER, 0, this.viewFilter.ordinal(), "", null);
        }).bounds(this.leftPos + 158, this.topPos + 18, 54, 16).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.tab.storage"), b -> switchTab(1))
                .bounds(this.leftPos + 8, this.topPos + 2, 44, 16).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.tab.network"), b -> switchTab(2))
                .bounds(this.leftPos + 56, this.topPos + 2, 78, 16).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.tab.items"), b -> switchTab(0))
                .bounds(this.leftPos + 160, this.topPos + 2, 52, 16).build());
        this.savePatternButton = this.addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.save_pattern"), b ->
                send(TerminalAction.SAVE_PATTERN, 0, 0, "", null)
        ).bounds(this.leftPos + ControllerGuiLayout.PATTERN_X, this.topPos + ControllerGuiLayout.patternButtonY(), 94, 16).build());
        this.nameBox = new EditBox(this.font, this.leftPos + 8, this.topPos + 42, 140, 14, Component.translatable("gui.unifiedstorage.name"));
        this.nameBox.setMaxLength(32);
        this.nameBox.setHint(Component.translatable("gui.unifiedstorage.name"));
        this.addRenderableWidget(this.nameBox);
        this.renameButton = this.addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.rename"), b ->
                send(TerminalAction.RENAME, 0, 0, this.nameBox.getValue(), null)
        ).bounds(this.leftPos + 152, this.topPos + 40, 60, 16).build());
        this.colorBox = new EditBox(this.font, this.leftPos + 68, this.topPos + 170, 70, 14, Component.translatable("gui.unifiedstorage.color_hex"));
        this.colorBox.setMaxLength(7);
        this.colorBox.setHint(Component.literal("#RRGGBB"));
        this.addRenderableWidget(this.colorBox);
        this.applyColorButton = this.addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.color_apply"), b -> applyHexColor())
                .bounds(this.leftPos + 142, this.topPos + 170, 70, 16).build());
        if (!previousSearch.isEmpty()) {
            // 段数変更で作り直しても検索語を残す
            this.search.setValue(previousSearch);
        }
        if (ClientTerminalState.tab() == 0) {
            // 一覧タブだけ段数を変えられる
            this.addRenderableWidget(Button.builder(Component.literal("-"), b -> changeRows(-1))
                    .bounds(this.leftPos + 184, this.topPos + ControllerGuiLayout.countsY() - 3, 14, 12).build());
            this.addRenderableWidget(Button.builder(Component.literal("+"), b -> changeRows(1))
                    .bounds(this.leftPos + 200, this.topPos + ControllerGuiLayout.countsY() - 3, 14, 12).build());
        }
        if (!this.opened) {
            this.opened = true;
            send(TerminalAction.REQUEST_SYNC, 0, 0, "", null);
        }
        send(TerminalAction.SET_ROWS, 0, ControllerGuiLayout.rows(), "", null);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // ワールドが見えるよう、画面全体はごく薄くする
        graphics.fill(0, 0, this.width, this.height, 0x14000000);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int left = this.leftPos;
        int top = this.topPos;
        // ワールドが透ける半透明パネルと細い枠
        graphics.fill(left, top, left + this.imageWidth, top + this.imageHeight, 0x3A10141C);
        graphics.fill(left, top, left + this.imageWidth, top + 1, 0x88D0D8E0);
        graphics.fill(left, top + this.imageHeight - 1, left + this.imageWidth, top + this.imageHeight, 0x88D0D8E0);
        graphics.fill(left, top, left + 1, top + this.imageHeight, 0x88D0D8E0);
        graphics.fill(left + this.imageWidth - 1, top, left + this.imageWidth, top + this.imageHeight, 0x88D0D8E0);
        // タブ行の背景を付け、倉庫・ネットワーク・一覧を見つけやすくする
        graphics.fill(left + 2, top + 1, left + this.imageWidth - 2, top + 18, 0x5510141C);
        if (ClientTerminalState.tab() == 0) {
            drawSlotGrid(graphics, left + ControllerGuiLayout.ITEM_X, top + ControllerGuiLayout.ITEM_Y, ControllerGuiLayout.COLS, ControllerGuiLayout.rows());
            // 作業台の 3x3 と結果枠
            drawSlotGrid(graphics, left + ControllerGuiLayout.CRAFT_X, top + ControllerGuiLayout.craftY(), 3, 3);
            drawArrow(graphics, left + ControllerGuiLayout.CRAFT_X + 58, top + ControllerGuiLayout.resultY() + 5);
            drawSlot(graphics, left + ControllerGuiLayout.RESULT_X, top + ControllerGuiLayout.resultY());
        }
        // 半透明でも枠が見えるよう、プレイヤーインベントリだけ濃い下地を敷く
        drawInventoryGrid(graphics, left, top);
    }

    private static void drawSlotGrid(GuiGraphics graphics, int x, int y, int cols, int rows) {
        drawSlotGrid(graphics, x, y, cols, rows, false);
    }

    private static void drawSlotGrid(GuiGraphics graphics, int x, int y, int cols, int rows, boolean inventory) {
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                int slotX = x + col * 18;
                int slotY = y + row * 18;
                if (inventory) {
                    // プレイヤー枠は濃いスロットで描く
                    drawInventorySlot(graphics, slotX, slotY);
                } else {
                    drawSlot(graphics, slotX, slotY);
                }
            }
        }
    }

    private static void drawInventoryGrid(GuiGraphics graphics, int left, int top) {
        int x = left + ControllerGuiLayout.INV_X;
        int invY = top + ControllerGuiLayout.invY();
        int hotbarY = top + ControllerGuiLayout.hotbarY();
        // 木目が透けても 9x3 とホットバーの範囲が分かる下地
        graphics.fill(x - 3, invY - 3, x + 9 * 18 + 3, hotbarY + 18 + 3, 0x8810141C);
        drawSlotGrid(graphics, x, invY, 9, 3, true);
        // ホットバーはメイン枠と分けて描く
        drawSlotGrid(graphics, x, hotbarY, 9, 1, true);
    }

    private static void drawSlot(GuiGraphics graphics, int x, int y) {
        // 中は薄く残し、枠は見える濃さにする
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0x18000000);
        graphics.fill(x, y, x + 18, y + 1, 0xCCD0D8E0);
        graphics.fill(x, y + 17, x + 18, y + 18, 0xCCD0D8E0);
        graphics.fill(x, y, x + 1, y + 18, 0xCCD0D8E0);
        graphics.fill(x + 17, y, x + 18, y + 18, 0xCCD0D8E0);
    }

    private void drawPlayerSlotFrames(GuiGraphics graphics) {
        // 結果枠と作業台も含め、有効なスロットへ枠を重ねる
        for (int i = 0; i < this.menu.slots.size(); i++) {
            Slot slot = this.menu.slots.get(i);
            if (!slot.isActive()) {
                continue;
            }
            int x = this.leftPos + slot.x;
            int y = this.topPos + slot.y;
            // 中身は塗らず、枠線だけをアイテムの手前へ出す
            graphics.fill(x, y, x + 18, y + 1, 0xFFF2F6FA);
            graphics.fill(x, y + 17, x + 18, y + 18, 0xFF9AA6B2);
            graphics.fill(x, y, x + 1, y + 18, 0xFFF2F6FA);
            graphics.fill(x + 17, y, x + 18, y + 18, 0xFF9AA6B2);
        }
    }

    private void placeGui() {
        this.leftPos = (this.width - this.imageWidth) / 2;
        if (this.imageHeight > this.height) {
            // GUI が画面より高いときは、下のインベントリを画面内へ残す
            this.topPos = this.height - this.imageHeight;
            return;
        }
        // 収まるときは中央寄せする
        this.topPos = Math.max(0, (this.height - this.imageHeight) / 2);
    }

    private static void drawInventorySlot(GuiGraphics graphics, int x, int y) {
        // プレイヤー枠は内側を暗くして、アイテム置き場だと分かるようにする
        graphics.fill(x, y, x + 18, y + 18, 0xCC0A0E14);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xAA1C2430);
        graphics.fill(x, y, x + 18, y + 1, 0xFFE8EEF4);
        graphics.fill(x, y + 17, x + 18, y + 18, 0xFF8A96A4);
        graphics.fill(x, y, x + 1, y + 18, 0xFFE8EEF4);
        graphics.fill(x + 17, y, x + 18, y + 18, 0xFF8A96A4);
    }

    private static void drawArrow(GuiGraphics graphics, int x, int y) {
        // 作業台から結果枠への向きを示す
        graphics.fill(x, y + 3, x + 10, y + 5, 0xCCD0D8E0);
        graphics.fill(x + 8, y + 1, x + 12, y + 7, 0xCCD0D8E0);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        // アイテム描画の後に枠を重ね、インベントリグリッドを必ず見せる
        drawPlayerSlotFrames(graphics);
        S2CTerminalSyncPayload sync = ClientTerminalState.last();
        if (sync == null) {
            return;
        }
        graphics.drawString(this.font, sync.networkName(), this.leftPos + 8, this.topPos + 36, 0xE0E0E0, false);
        graphics.drawString(
                this.font,
                Component.translatable("gui.unifiedstorage.counts", sync.storageCount(), sync.itemCount()),
                this.leftPos + 8,
                this.topPos + ControllerGuiLayout.countsY(),
                0xA0A0A0,
                false
        );
        if (this.savePatternButton != null) {
            this.savePatternButton.visible = ClientTerminalState.tab() == 0;
        }
        boolean networkTab = ClientTerminalState.tab() == 2;
        if (this.nameBox != null) {
            this.nameBox.visible = networkTab;
            // 入力中でなければ、同期された名前を入れる
            if (networkTab && !this.nameBox.isFocused() && !this.nameBox.getValue().equals(sync.networkName())) {
                this.nameBox.setValue(sync.networkName());
            }
        }
        if (this.renameButton != null) {
            this.renameButton.visible = networkTab;
        }
        if (this.colorBox != null) {
            this.colorBox.visible = networkTab;
            // 入力中でなければ、同期された色を #RRGGBB で入れる
            if (networkTab && !this.colorBox.isFocused()) {
                String hex = NetworkColor.formatHex(sync.color());
                if (!this.colorBox.getValue().equals(hex)) {
                    this.colorBox.setValue(hex);
                }
            }
        }
        if (this.applyColorButton != null) {
            this.applyColorButton.visible = networkTab;
        }
        if (ClientTerminalState.tab() == 0) {
            renderItems(graphics, sync, mouseX, mouseY);
            renderPatterns(graphics, sync);
        } else if (ClientTerminalState.tab() == 1) {
            renderStorages(graphics, sync);
        } else {
            renderNetwork(graphics, sync, mouseX, mouseY);
        }
        // アイテム描画の後に説明を出し、GUI の下へ潜らせない
        this.renderFrontTooltip(graphics, mouseX, mouseY);
    }

    private void renderItems(GuiGraphics graphics, S2CTerminalSyncPayload sync, int mouseX, int mouseY) {
        int gridLeft = this.leftPos + ControllerGuiLayout.ITEM_X;
        int gridTop = this.topPos + ControllerGuiLayout.ITEM_Y;
        int gridRight = gridLeft + ControllerGuiLayout.COLS * 18;
        int gridBottom = gridTop + ControllerGuiLayout.rows() * 18;
        graphics.enableScissor(gridLeft, gridTop, gridRight, gridBottom);
        List<S2CTerminalSyncPayload.SyncedEntry> pageEntries = pageEntries(sync);
        for (int i = 0; i < pageEntries.size(); i++) {
            int x = gridLeft + (i % ControllerGuiLayout.COLS) * 18;
            int y = gridTop + (i / ControllerGuiLayout.COLS) * 18;
            S2CTerminalSyncPayload.SyncedEntry entry = pageEntries.get(i);
            ItemStack stack = entry.key().toStack((int) Math.min(Integer.MAX_VALUE, entry.count()));
            graphics.renderItem(stack, x, y);
            graphics.renderItemDecorations(this.font, stack, x, y, "");
            drawSmallCount(graphics, x, y, entry.count());
        }
        graphics.disableScissor();
        int pageCount = itemPageCount(sync);
        this.itemPage = Mth.clamp(this.itemPage, 0, Math.max(0, pageCount - ControllerGuiLayout.rows()));
        // 掴んでいる間は先行位置を使う
        int page = this.previewPage >= 0 ? this.previewPage : this.itemPage;
        drawScrollbar(graphics, page, pageCount, ControllerGuiLayout.rows());
    }

    /**
     * 一覧・スロットの説明を GUI より手前へ出す。
     */
    public void renderFrontTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.pose().pushPose();
        // JEI などの後描画より手前にするため Z を上げる
        graphics.pose().translate(0.0F, 0.0F, 400.0F);
        this.renderTooltip(graphics, mouseX, mouseY);
        ItemStack hovered = hoveredVirtualStack(mouseX, mouseY);
        if (!hovered.isEmpty()) {
            graphics.renderTooltip(this.font, hovered, mouseX, mouseY);
        }
        graphics.pose().popPose();
    }

    private ItemStack hoveredVirtualStack(int mouseX, int mouseY) {
        S2CTerminalSyncPayload sync = ClientTerminalState.last();
        if (sync == null || ClientTerminalState.tab() != 0) {
            return ItemStack.EMPTY;
        }
        int gridTop = this.topPos + ControllerGuiLayout.ITEM_Y;
        int gridBottom = gridTop + ControllerGuiLayout.rows() * 18;
        List<S2CTerminalSyncPayload.SyncedEntry> pageEntries = pageEntries(sync);
        for (int i = 0; i < pageEntries.size(); i++) {
            int x = this.leftPos + ControllerGuiLayout.ITEM_X + (i % ControllerGuiLayout.COLS) * 18;
            int y = gridTop + (i / ControllerGuiLayout.COLS) * 18;
            if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16 && mouseY >= gridTop && mouseY < gridBottom) {
                S2CTerminalSyncPayload.SyncedEntry entry = pageEntries.get(i);
                return entry.key().toStack((int) Math.min(Integer.MAX_VALUE, entry.count()));
            }
        }
        return ItemStack.EMPTY;
    }

    private void renderStorages(GuiGraphics graphics, S2CTerminalSyncPayload sync) {
        int visible = ControllerGuiLayout.storageVisible();
        int maxScroll = Math.max(0, sync.storages().size() - visible);
        this.storageScroll = Mth.clamp(this.storageScroll, 0, maxScroll);
        int y = this.topPos + ControllerGuiLayout.ITEM_Y;
        for (int i = 0; i < visible; i++) {
            int index = this.storageScroll + i;
            if (index >= sync.storages().size()) {
                break;
            }
            S2CTerminalSyncPayload.SyncedStorage storage = sync.storages().get(index);
            String line = Component.translatable(
                    "gui.unifiedstorage.storage_line",
                    storage.pos.toShortString(),
                    storage.priority,
                    statusText(storage.status)
            ).getString();
            graphics.drawString(this.font, line, this.leftPos + 8, y, 0xFFFFFF, false);
            y += 10;
        }
        // 倉庫タブは一覧行数に合わせた高さでバーを出す
        drawScrollbar(graphics, this.storageScroll, Math.max(visible, sync.storages().size()), visible, visible * 10);
    }

    private void renderNetwork(GuiGraphics graphics, S2CTerminalSyncPayload sync, int mouseX, int mouseY) {
        graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.name_hint"), this.leftPos + 8, this.topPos + 58, 0xA0A0A0, false);
        graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.owner", sync.ownerName()), this.leftPos + 8, this.topPos + 72, 0xFFFFFF, false);
        graphics.drawString(
                this.font,
                Component.translatable(sync.publiclyAccessible() ? "gui.unifiedstorage.public_on" : "gui.unifiedstorage.public_off"),
                this.leftPos + 8,
                this.topPos + 84,
                0xFFFFFF,
                false
        );
        graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.public_hint"), this.leftPos + 8, this.topPos + 96, 0xA0A0A0, false);
        graphics.drawString(
                this.font,
                Component.translatable("gui.unifiedstorage.loaded", sync.stats().loadedStorages, sync.stats().registeredStorages),
                this.leftPos + 8,
                this.topPos + 110,
                0xFFFFFF,
                false
        );
        graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.item_total", sync.stats().totalItems), this.leftPos + 8, this.topPos + 122, 0xFFFFFF, false);
        graphics.drawString(
                this.font,
                Component.translatable("gui.unifiedstorage.slot_total", sync.stats().usedSlots, sync.stats().totalSlots),
                this.leftPos + 8,
                this.topPos + 134,
                0xFFFFFF,
                false
        );
        graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.links", sync.connections().size()), this.leftPos + 8, this.topPos + 146, 0xFFFFFF, false);
        graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.link_hint"), this.leftPos + 8, this.topPos + 158, 0xA0A0A0, false);
        graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.color"), this.leftPos + 8, this.topPos + 174, 0xFFFFFF, false);
        graphics.fill(this.leftPos + 48, this.topPos + 172, this.leftPos + 64, this.topPos + 186, 0xFF000000 | sync.color());
        for (int i = 0; i < COLOR_PRESETS.length; i++) {
            int x = this.leftPos + 8 + (i % 6) * 18;
            int y = this.topPos + 190 + (i / 6) * 18;
            graphics.fill(x, y, x + 16, y + 16, 0xFF000000 | COLOR_PRESETS[i]);
            if (sync.color() == COLOR_PRESETS[i]) {
                graphics.fill(x, y, x + 16, y + 1, 0xFFFFFFFF);
                graphics.fill(x, y + 15, x + 16, y + 16, 0xFFFFFFFF);
            }
        }
        if (mouseX >= this.leftPos + 8 && mouseX < this.leftPos + 8 + 6 * 18 && mouseY >= this.topPos + 190 && mouseY < this.topPos + 226) {
            graphics.renderTooltip(this.font, Component.translatable("gui.unifiedstorage.color_hint"), mouseX, mouseY);
        }
    }

    private static String statusText(com.coffin299.unifiedstorage.storage.StorageStatus status) {
        return Component.translatable("gui.unifiedstorage.status." + status.name().toLowerCase()).getString();
    }

    private void renderPatterns(GuiGraphics graphics, S2CTerminalSyncPayload sync) {
        int y = this.topPos + ControllerGuiLayout.patternY();
        for (int i = 0; i < sync.patterns().size() && i < 3; i++) {
            CraftingPattern pattern = sync.patterns().get(i);
            graphics.drawString(this.font, pattern.name(), this.leftPos + ControllerGuiLayout.PATTERN_X, y, 0xFFFFFF, false);
            y += 10;
        }
    }

    private void drawScrollbar(GuiGraphics graphics, int scroll, int total, int visible) {
        // 一覧タブは表示段数分の高さを使う
        drawScrollbar(graphics, scroll, total, visible, ControllerGuiLayout.rows() * 18);
    }

    private void drawScrollbar(GuiGraphics graphics, int scroll, int total, int visible, int height) {
        int x = scrollbarLeft();
        int y = this.topPos + ControllerGuiLayout.ITEM_Y;
        // 掴みやすいよう、以前より太いバーにする
        graphics.fill(x, y, x + 8, y + height, 0x99000000);
        int maxScroll = Math.max(0, total - visible);
        int thumb = maxScroll == 0 ? height : Math.max(12, height * visible / Math.max(visible, total));
        int thumbY = y + (maxScroll == 0 ? 0 : (height - thumb) * scroll / maxScroll);
        graphics.fill(x, thumbY, x + 8, thumbY + thumb, 0xFFE8F2FF);
    }

    /**
     * 画面イベントからスクロールバー押下を受け取る。
     */
    public boolean beginScrollbarDrag(double mouseX, double mouseY, int button) {
        S2CTerminalSyncPayload sync = ClientTerminalState.last();
        // 左クリック以外と、バー外の押下は扱わない
        if (button != 0 || !hitScrollbar(mouseX, mouseY, sync)) {
            return false;
        }
        this.draggingScrollbar = true;
        applyScrollbar(mouseY, sync);
        return true;
    }

    /**
     * 掴んでいるスクロールバーをマウス位置へ追従させる。
     */
    public boolean dragScrollbar(double mouseY) {
        // 掴んでいなければ画面側のドラッグへ任せる
        if (!this.draggingScrollbar) {
            return false;
        }
        applyScrollbar(mouseY, ClientTerminalState.last());
        return true;
    }

    /**
     * スクロールバーの掴みを解除する。
     */
    public boolean endScrollbarDrag() {
        // 掴んでいたときだけ解除を消費する
        if (!this.draggingScrollbar) {
            return false;
        }
        this.draggingScrollbar = false;
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // 右余白のクリックは一覧操作より先にバーへ渡す
        if (beginScrollbarDrag(mouseX, mouseY, button)) {
            return true;
        }
        S2CTerminalSyncPayload sync = ClientTerminalState.last();
        if (ClientTerminalState.tab() == 0 && sync != null) {
            int gridTop = this.topPos + ControllerGuiLayout.ITEM_Y;
            int gridBottom = gridTop + ControllerGuiLayout.rows() * 18;
            List<S2CTerminalSyncPayload.SyncedEntry> pageEntries = pageEntries(sync);
            for (int i = 0; i < pageEntries.size(); i++) {
                int x = this.leftPos + ControllerGuiLayout.ITEM_X + (i % ControllerGuiLayout.COLS) * 18;
                int y = gridTop + (i / ControllerGuiLayout.COLS) * 18;
                if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16 && mouseY >= gridTop && mouseY < gridBottom) {
                    ItemStackKey key = pageEntries.get(i).key();
                    boolean shift = hasShiftDown();
                    if (button == 1) {
                        send(TerminalAction.EXTRACT_ONE, i, 0, "", key);
                    } else if (shift) {
                        // サーバー側で 1 スタック分に制限する
                        send(TerminalAction.EXTRACT_ALL, i, 0, "", key);
                    } else {
                        send(TerminalAction.EXTRACT_STACK, i, 0, "", key);
                    }
                    return true;
                }
            }
        } else if (ClientTerminalState.tab() == 1 && sync != null) {
            int y = this.topPos + ControllerGuiLayout.ITEM_Y;
            for (int i = 0; i < ControllerGuiLayout.storageVisible(); i++) {
                int index = this.storageScroll + i;
                if (index >= sync.storages().size()) {
                    break;
                }
                if (mouseY >= y && mouseY < y + 10 && mouseX < this.leftPos + ControllerGuiLayout.WIDTH - 8) {
                    S2CTerminalSyncPayload.SyncedStorage storage = sync.storages().get(index);
                    String key = storage.dimension + "@" + storage.pos.getX() + "," + storage.pos.getY() + "," + storage.pos.getZ();
                    if (button == 1) {
                        send(TerminalAction.UNLINK_STORAGE, index, 0, key, null);
                    } else {
                        send(TerminalAction.SET_PRIORITY, index, storage.priority + 1, key, null);
                    }
                    return true;
                }
                y += 10;
            }
        } else if (ClientTerminalState.tab() == 2) {
            if (mouseY >= this.topPos + 84 && mouseY < this.topPos + 106) {
                send(TerminalAction.TOGGLE_PUBLIC, 0, 0, "", null);
                return true;
            }
            if (mouseY >= this.topPos + 146 && mouseY < this.topPos + 168) {
                send(TerminalAction.DISCONNECT, 0, 0, "", null);
                return true;
            }
            for (int i = 0; i < COLOR_PRESETS.length; i++) {
                int x = this.leftPos + 8 + (i % 6) * 18;
                int y = this.topPos + 190 + (i / 6) * 18;
                if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
                    send(TerminalAction.SET_COLOR, 0, COLOR_PRESETS[i], NetworkColor.formatHex(COLOR_PRESETS[i]), null);
                    if (this.colorBox != null) {
                        // 見本を押したら HEX 欄も同じ色にする
                        this.colorBox.setValue(NetworkColor.formatHex(COLOR_PRESETS[i]));
                    }
                    return true;
                }
            }
        }
        if (sync != null && ClientTerminalState.tab() == 0) {
            int y = this.topPos + ControllerGuiLayout.patternY();
            for (int i = 0; i < sync.patterns().size() && i < 3; i++) {
                if (mouseY >= y && mouseY < y + 10 && mouseX >= this.leftPos + ControllerGuiLayout.PATTERN_X) {
                    if (button == 1) {
                        send(TerminalAction.DELETE_PATTERN, i, 0, "", null);
                    } else {
                        send(TerminalAction.CRAFT_PATTERN, i, 0, "", null);
                    }
                    return true;
                }
                y += 10;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragScrollbar(mouseY)) {
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        boolean released = endScrollbarDrag();
        // バー操作を終えたあとも、画面側の離し処理は通す
        return super.mouseReleased(mouseX, mouseY, button) || released;
    }

    private boolean hitScrollbar(double mouseX, double mouseY, S2CTerminalSyncPayload sync) {
        if (sync == null || (ClientTerminalState.tab() != 0 && ClientTerminalState.tab() != 1)) {
            return false;
        }
        int x = scrollbarLeft();
        int y = this.topPos + ControllerGuiLayout.ITEM_Y;
        int height = scrollbarHeight();
        if (ClientTerminalState.tab() == 0) {
            int buttonY = this.topPos + ControllerGuiLayout.countsY() - 3;
            // 段数ボタンの上ではバー判定を外す
            if (mouseY >= buttonY && mouseX >= this.leftPos + 184) {
                return false;
            }
        }
        // バー本体だけでなく、GUI 右端までの余白も掴めるようにする
        return mouseX >= x - 2 && mouseX < this.leftPos + this.imageWidth - 2 && mouseY >= y && mouseY < y + height;
    }

    private void applyScrollbar(double mouseY, S2CTerminalSyncPayload sync) {
        if (sync == null) {
            return;
        }
        int y = this.topPos + ControllerGuiLayout.ITEM_Y;
        int height = scrollbarHeight();
        // バー上の相対位置を 0〜1 に収める
        double ratio = Mth.clamp((mouseY - y) / Math.max(1, height), 0.0D, 1.0D);
        if (ClientTerminalState.tab() == 0) {
            int maxScroll = Math.max(0, itemPageCount(sync) - ControllerGuiLayout.rows());
            int next = (int) Math.round(ratio * maxScroll);
            // 検索後の一覧は画面側でページを動かす
            this.previewPage = next;
            this.itemPage = next;
            return;
        }
        if (ClientTerminalState.tab() == 1) {
            int maxScroll = Math.max(0, sync.storages().size() - ControllerGuiLayout.storageVisible());
            this.storageScroll = (int) Math.round(ratio * maxScroll);
        }
    }

    private int scrollbarLeft() {
        // 9 列グリッドの右隣
        return this.leftPos + ControllerGuiLayout.ITEM_X + ControllerGuiLayout.COLS * 18 + 2;
    }

    private int scrollbarHeight() {
        if (ClientTerminalState.tab() == 1) {
            // 倉庫タブは表示行 * 10px
            return ControllerGuiLayout.storageVisible() * 10;
        }
        // 一覧タブは表示段数 * 18px
        return ControllerGuiLayout.rows() * 18;
    }

    private List<S2CTerminalSyncPayload.SyncedEntry> filteredEntries(S2CTerminalSyncPayload sync) {
        List<S2CTerminalSyncPayload.SyncedEntry> matched = new ArrayList<>();
        String query = this.search == null ? "" : this.search.getValue();
        for (S2CTerminalSyncPayload.SyncedEntry entry : sync.entries()) {
            // 表示名、日本語名、アイテム ID のいずれかで当たれば残す
            if (ItemSearch.matches(entry.key().prototype(), query)) {
                matched.add(entry);
            }
        }
        return matched;
    }

    private List<S2CTerminalSyncPayload.SyncedEntry> pageEntries(S2CTerminalSyncPayload sync) {
        List<S2CTerminalSyncPayload.SyncedEntry> matched = filteredEntries(sync);
        int cols = ControllerGuiLayout.COLS;
        int from = this.itemPage * cols;
        int to = Math.min(matched.size(), from + cols * ControllerGuiLayout.rows());
        if (from >= matched.size()) {
            return List.of();
        }
        return matched.subList(from, to);
    }

    private int itemPageCount(S2CTerminalSyncPayload sync) {
        int size = filteredEntries(sync).size();
        // 空でも 1 行分のページ数として扱う
        return Math.max(1, (size + ControllerGuiLayout.COLS - 1) / ControllerGuiLayout.COLS);
    }

    private boolean typing() {
        // フォーカス中の入力欄だけ、インベントリキーを文字入力として扱う
        return this.getFocused() instanceof EditBox box && box.canConsumeInput();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        S2CTerminalSyncPayload sync = ClientTerminalState.last();
        if (sync == null || scrollY == 0.0) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        int gridLeft = this.leftPos + ControllerGuiLayout.ITEM_X;
        int gridTop = this.topPos + ControllerGuiLayout.ITEM_Y;
        // バーと右余白の上でもホイールで動かせるようにする
        int gridRight = this.leftPos + this.imageWidth;
        int gridBottom = gridTop + ControllerGuiLayout.rows() * 18;
        if (mouseX < gridLeft || mouseX >= gridRight || mouseY < gridTop || mouseY >= gridBottom) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        int step = scrollY > 0.0 ? -1 : 1;
        if (ClientTerminalState.tab() == 0) {
            int maxScroll = Math.max(0, itemPageCount(sync) - ControllerGuiLayout.rows());
            int next = Mth.clamp(this.itemPage + step, 0, maxScroll);
            this.itemPage = next;
            this.previewPage = -1;
            return true;
        }
        if (ClientTerminalState.tab() == 1) {
            int maxScroll = Math.max(0, sync.storages().size() - ControllerGuiLayout.storageVisible());
            this.storageScroll = Mth.clamp(this.storageScroll + step, 0, maxScroll);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // ESC 以外は入力欄へ渡し、E で GUI を閉じない
        if (typing() && keyCode != GLFW.GLFW_KEY_ESCAPE) {
            EditBox box = (EditBox) this.getFocused();
            if (box == this.nameBox && keyCode == GLFW.GLFW_KEY_ENTER) {
                send(TerminalAction.RENAME, 0, 0, this.nameBox.getValue(), null);
                return true;
            }
            if (box == this.colorBox && keyCode == GLFW.GLFW_KEY_ENTER) {
                applyHexColor();
                return true;
            }
            box.keyPressed(keyCode, scanCode, modifiers);
            // 文字キーは EditBox が false を返すので、ここで必ず消費する
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void applyHexColor() {
        Integer color = NetworkColor.parseHex(this.colorBox == null ? "" : this.colorBox.getValue());
        if (color == null) {
            // 読めない文字なら送らない
            return;
        }
        send(TerminalAction.SET_COLOR, 0, color, NetworkColor.formatHex(color), null);
        this.colorBox.setValue(NetworkColor.formatHex(color));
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

    private void drawSmallCount(GuiGraphics graphics, int x, int y, long count) {
        if (count <= 1) {
            return;
        }
        String text = String.valueOf(count);
        float scale = 0.5F;
        int width = this.font.width(text);
        if (width * scale > 16.0F) {
            // 桁が多いときはスロット幅に収まるまで縮める
            scale = 16.0F / width;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(x + 17.0F - width * scale, y + 17.0F - 8.0F * scale, 200.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(this.font, text, 0, 0, 0xFFFFFF, true);
        graphics.pose().popPose();
    }

    private void applyRowLimit() {
        int fit = ControllerGuiLayout.maxRowsFor(this.height);
        int wanted = Math.min(ClientTerminalState.rows(), fit);
        ClientTerminalState.setRows(wanted);
        // 最小段数でも高いときは、さらに段数を下げてインベントリを画面内へ入れる
        while (ControllerGuiLayout.rows() > ControllerGuiLayout.MIN_ROWS && ControllerGuiLayout.height() > this.height) {
            ClientTerminalState.setRows(ControllerGuiLayout.rows() - 1);
        }
    }

    private void switchTab(int tab) {
        ClientTerminalState.setTab(tab);
        // タブごとに下側の枠位置が変わるので作り直す
        this.rebuildWidgets();
    }

    private void changeRows(int delta) {
        int fit = ControllerGuiLayout.maxRowsFor(this.height);
        int next = Mth.clamp(ControllerGuiLayout.rows() + delta, ControllerGuiLayout.MIN_ROWS, fit);
        if (next == ControllerGuiLayout.rows()) {
            return;
        }
        ClientTerminalState.setRows(next);
        send(TerminalAction.SET_ROWS, 0, next, "", null);
        // 段数が変わったら枠とボタン位置を作り直す
        this.rebuildWidgets();
    }

    private Component sortLabel() {
        return Component.translatable("gui.unifiedstorage.sort." + this.sortMode.name().toLowerCase());
    }

    private Component filterLabel() {
        return Component.translatable("gui.unifiedstorage.filter." + this.viewFilter.name().toLowerCase());
    }
}
