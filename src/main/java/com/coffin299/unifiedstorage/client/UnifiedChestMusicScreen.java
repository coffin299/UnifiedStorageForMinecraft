package com.coffin299.unifiedstorage.client;

import com.coffin299.unifiedstorage.client.music.ClientMusicState;
import com.coffin299.unifiedstorage.client.music.ClientUpload;
import com.coffin299.unifiedstorage.item.NetworkMusicDiscItem;
import com.coffin299.unifiedstorage.menu.UnifiedChestMusicMenu;
import com.coffin299.unifiedstorage.music.packet.C2SDiscCreatePayload;
import com.coffin299.unifiedstorage.music.packet.C2SLibraryQueryPayload;
import com.coffin299.unifiedstorage.music.packet.C2STrackDeletePayload;
import com.coffin299.unifiedstorage.music.packet.C2STrackEditPayload;
import com.coffin299.unifiedstorage.music.packet.MusicTrackSummary;
import com.coffin299.unifiedstorage.music.packet.S2CUploadResultPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.UUID;

/**
 * Unified Chest Music の GUI。ライブラリ / アップロード / 完了を切り替える。
 */
public class UnifiedChestMusicScreen extends AbstractContainerScreen<UnifiedChestMusicMenu> {
    private EditBox titleSearch;
    private EditBox artistSearch;
    private EditBox titleBox;
    private EditBox artistBox;
    private EditBox editTitleBox;
    private EditBox editArtistBox;
    private EditBox editFileBox;
    private UUID selectedTrack;
    private boolean confirmDelete;
    private int lastTab = -1;
    // ライブラリ同期でボタンを組み直したかを判定する
    private boolean lastAdmin;

    public UnifiedChestMusicScreen(UnifiedChestMusicMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 248;
        this.imageHeight = 214;
        this.inventoryLabelY = 10000;
        this.titleLabelY = 6;
    }

    @Override
    protected void init() {
        super.init();
        rebuild();
        queryLibrary();
    }

    /**
     * ライブラリ同期後にボタン構成を更新する。
     */
    public void onLibraryUpdated() {
        if (ClientMusicState.tab() == 0) {
            rebuild();
        }
    }

    private void rebuild() {
        // 組み直し前の入力値を保持する
        String titleQuery = this.titleSearch == null ? "" : this.titleSearch.getValue();
        String artistQuery = this.artistSearch == null ? "" : this.artistSearch.getValue();
        String uploadTitle = this.titleBox == null ? "" : this.titleBox.getValue();
        String uploadArtist = this.artistBox == null ? "" : this.artistBox.getValue();
        String editTitle = this.editTitleBox == null ? "" : this.editTitleBox.getValue();
        String editArtist = this.editArtistBox == null ? "" : this.editArtistBox.getValue();
        String editFile = this.editFileBox == null ? "" : this.editFileBox.getValue();
        this.clearWidgets();
        this.lastTab = ClientMusicState.tab();
        this.lastAdmin = ClientMusicState.admin();
        addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.music.tab.library"), b -> {
            ClientMusicState.setTab(0);
            rebuild();
        }).bounds(this.leftPos + 8, this.topPos + 18, 70, 16).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.music.tab.upload"), b -> {
            ClientMusicState.setTab(1);
            rebuild();
        }).bounds(this.leftPos + 82, this.topPos + 18, 80, 16).build());
        if (ClientMusicState.tab() == 0) {
            this.titleSearch = addRenderableWidget(new EditBox(this.font, this.leftPos + 8, this.topPos + 38, 100, 14, Component.translatable("gui.unifiedstorage.music.search_title")));
            this.artistSearch = addRenderableWidget(new EditBox(this.font, this.leftPos + 112, this.topPos + 38, 100, 14, Component.translatable("gui.unifiedstorage.music.search_artist")));
            this.titleSearch.setValue(titleQuery);
            this.artistSearch.setValue(artistQuery);
            addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.search"), b -> queryLibrary()).bounds(this.leftPos + 216, this.topPos + 36, 24, 16).build());
            this.editTitleBox = addRenderableWidget(new EditBox(this.font, this.leftPos + 52, this.topPos + 132, 188, 14, Component.translatable("gui.unifiedstorage.music.title")));
            this.editArtistBox = addRenderableWidget(new EditBox(this.font, this.leftPos + 52, this.topPos + 148, 188, 14, Component.translatable("gui.unifiedstorage.music.artist")));
            this.editFileBox = addRenderableWidget(new EditBox(this.font, this.leftPos + 52, this.topPos + 164, 188, 14, Component.translatable("gui.unifiedstorage.music.filename")));
            this.editTitleBox.setMaxLength(64);
            this.editArtistBox.setMaxLength(64);
            this.editFileBox.setMaxLength(128);
            if (this.selectedTrack == null) {
                this.editTitleBox.setValue(editTitle);
                this.editArtistBox.setValue(editArtist);
                this.editFileBox.setValue(editFile);
            } else {
                fillEditBoxes();
            }
            addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.music.prev"), b -> changePage(-1)).bounds(this.leftPos + 8, this.topPos + 186, 36, 16).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.music.next"), b -> changePage(1)).bounds(this.leftPos + 46, this.topPos + 186, 36, 16).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.music.create_disc"), b -> createDisc()).bounds(this.leftPos + 84, this.topPos + 186, 62, 16).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.music.save_edit"), b -> saveEdit()).bounds(this.leftPos + 148, this.topPos + 186, 44, 16).build());
            if (ClientMusicState.admin()) {
                // 確認ボタンを出すため、削除押下後に GUI を組み直す
                addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.music.delete"), b -> {
                    this.confirmDelete = true;
                    rebuild();
                }).bounds(this.leftPos + 194, this.topPos + 186, 46, 16).build());
            }
            if (this.confirmDelete) {
                addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.music.confirm"), b -> deleteSelected()).bounds(this.leftPos + 70, this.topPos + 90, 50, 16).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.music.cancel"), b -> {
                    this.confirmDelete = false;
                    rebuild();
                }).bounds(this.leftPos + 124, this.topPos + 90, 50, 16).build());
            }
        } else if (ClientMusicState.tab() == 1) {
            addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.music.choose_file"), b -> ClientUpload.chooseFile()).bounds(this.leftPos + 8, this.topPos + 38, 80, 16).build());
            this.titleBox = addRenderableWidget(new EditBox(this.font, this.leftPos + 8, this.topPos + 78, 180, 14, Component.translatable("gui.unifiedstorage.music.title")));
            this.artistBox = addRenderableWidget(new EditBox(this.font, this.leftPos + 8, this.topPos + 100, 180, 14, Component.translatable("gui.unifiedstorage.music.artist")));
            this.titleBox.setValue(uploadTitle);
            this.artistBox.setValue(uploadArtist);
            addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.music.upload"), b -> startUpload()).bounds(this.leftPos + 8, this.topPos + 186, 80, 16).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.music.cancel"), b -> ClientUpload.cancel()).bounds(this.leftPos + 92, this.topPos + 186, 70, 16).build());
        } else {
            addRenderableWidget(Button.builder(Component.translatable("gui.unifiedstorage.music.tab.library"), b -> {
                ClientMusicState.clearResult();
                ClientMusicState.setTab(0);
                rebuild();
            }).bounds(this.leftPos + 8, this.topPos + 186, 80, 16).build());
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (this.lastTab != ClientMusicState.tab() || this.lastAdmin != ClientMusicState.admin()) {
            rebuild();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int left = this.leftPos;
        int top = this.topPos;
        graphics.fill(left, top, left + this.imageWidth, top + this.imageHeight, 0x6610141C);
        graphics.fill(left, top, left + this.imageWidth, top + 1, 0x88D0D8E0);
        graphics.fill(left, top + this.imageHeight - 1, left + this.imageWidth, top + this.imageHeight, 0x88D0D8E0);
        graphics.fill(left, top, left + 1, top + this.imageHeight, 0x88D0D8E0);
        graphics.fill(left + this.imageWidth - 1, top, left + this.imageWidth, top + this.imageHeight, 0x88D0D8E0);
        if (ClientMusicState.tab() == 0) {
            renderLibrary(graphics);
        } else if (ClientMusicState.tab() == 1) {
            renderUpload(graphics);
        } else {
            renderResult(graphics);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (ClientMusicState.tab() == 0 && !this.confirmDelete) {
            int index = 0;
            for (MusicTrackSummary track : ClientMusicState.tracks()) {
                int y = this.topPos + 56 + index * 18;
                if (mouseX >= this.leftPos + 8 && mouseX < this.leftPos + 240 && mouseY >= y && mouseY < y + 16) {
                    this.selectedTrack = track.id();
                    fillEditBoxes();
                    return true;
                }
                index++;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // 入力中は ESC 以外を消費し、E で GUI を閉じない
        if (this.getFocused() instanceof EditBox focused && focused.canConsumeInput() && keyCode != GLFW.GLFW_KEY_ESCAPE) {
            focused.keyPressed(keyCode, scanCode, modifiers);
            // 文字キーは EditBox が false を返すので、ここで必ず消費する
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void renderLibrary(GuiGraphics graphics) {
        graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.music.page", ClientMusicState.page() + 1, ClientMusicState.pageCount()), this.leftPos + 8, this.topPos + 120, 0xE0E0E0, false);
        graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.music.title"), this.leftPos + 8, this.topPos + 134, 0xA0A0A0, false);
        graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.music.artist"), this.leftPos + 8, this.topPos + 150, 0xA0A0A0, false);
        graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.music.filename"), this.leftPos + 8, this.topPos + 166, 0xA0A0A0, false);
        if (ClientMusicState.tracks().isEmpty()) {
            graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.music.empty"), this.leftPos + 8, this.topPos + 60, 0xA0A0A0, false);
        }
        int index = 0;
        for (MusicTrackSummary track : ClientMusicState.tracks()) {
            int y = this.topPos + 56 + index * 18;
            int color = track.id().equals(this.selectedTrack) ? 0xFF3A5068 : 0x66182028;
            graphics.fill(this.leftPos + 8, y, this.leftPos + 240, y + 16, color);
            graphics.drawString(this.font, track.title() + " / " + track.artist(), this.leftPos + 10, y + 4, 0xFFFFFF, false);
            String meta = NetworkMusicDiscItem.formatDuration(track.durationSeconds()) + " " + track.format() + " " + track.fileSize();
            graphics.drawString(this.font, meta, this.leftPos + 150, y + 4, 0xC0C0C0, false);
            index++;
        }
        if (this.confirmDelete) {
            graphics.fill(this.leftPos + 20, this.topPos + 80, this.leftPos + 228, this.topPos + 132, 0xEE10141C);
            graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.music.delete_confirm"), this.leftPos + 28, this.topPos + 88, 0xFF8080, false);
        }
        if (!ClientMusicState.ffmpegAvailable()) {
            graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.music.ffmpeg_missing"), this.leftPos + 90, this.topPos + 120, 0xE0C070, false);
        }
    }

    private void renderUpload(GuiGraphics graphics) {
        graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.music.selected_file", ClientUpload.selectedName()), this.leftPos + 8, this.topPos + 58, 0xFFFFFF, false);
        graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.music.file_format", ClientUpload.format()), this.leftPos + 96, this.topPos + 40, 0xC0C0C0, false);
        graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.music.file_size", ClientUpload.size()), this.leftPos + 96, this.topPos + 52, 0xC0C0C0, false);
        graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.music.title"), this.leftPos + 192, this.topPos + 80, 0xA0A0A0, false);
        graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.music.artist"), this.leftPos + 192, this.topPos + 102, 0xA0A0A0, false);
        int barLeft = this.leftPos + 8;
        int barTop = this.topPos + 128;
        graphics.fill(barLeft, barTop, barLeft + 220, barTop + 10, 0xFF202830);
        int filled = (int) (220 * (ClientMusicState.progressPercent() / 100.0F));
        graphics.fill(barLeft, barTop, barLeft + filled, barTop + 10, 0xFF40C0C0);
        graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.music.progress", ClientMusicState.progressPercent()), this.leftPos + 8, this.topPos + 142, 0xE0E0E0, false);
        if (ClientMusicState.converting()) {
            graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.music.converting"), this.leftPos + 8, this.topPos + 154, 0xE0C070, false);
        }
        if (!ClientMusicState.ffmpegAvailable()) {
            int ffmpegY = ClientMusicState.converting() ? this.topPos + 166 : this.topPos + 154;
            graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.music.ffmpeg_missing"), this.leftPos + 8, ffmpegY, 0xE0C070, false);
        }
    }

    private void renderResult(GuiGraphics graphics) {
        S2CUploadResultPayload result = ClientMusicState.lastResult();
        if (result == null) {
            return;
        }
        graphics.drawString(this.font, Component.translatable(result.success() ? "gui.unifiedstorage.music.result_ok" : "gui.unifiedstorage.music.result_fail"), this.leftPos + 8, this.topPos + 48, result.success() ? 0x80FF80 : 0xFF8080, false);
        graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.music.title") + ": " + result.title(), this.leftPos + 8, this.topPos + 68, 0xFFFFFF, false);
        graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.music.artist") + ": " + result.artist(), this.leftPos + 8, this.topPos + 82, 0xFFFFFF, false);
        graphics.drawString(this.font, Component.translatable("gui.unifiedstorage.music.duration", NetworkMusicDiscItem.formatDuration(result.durationSeconds())), this.leftPos + 8, this.topPos + 96, 0xFFFFFF, false);
        graphics.drawString(this.font, Component.translatable(result.discCreated() ? "gui.unifiedstorage.music.disc_ok" : "gui.unifiedstorage.music.disc_fail"), this.leftPos + 8, this.topPos + 114, 0xC0E0FF, false);
    }

    private void queryLibrary() {
        String title = this.titleSearch == null ? "" : this.titleSearch.getValue();
        String artist = this.artistSearch == null ? "" : this.artistSearch.getValue();
        PacketDistributor.sendToServer(new C2SLibraryQueryPayload(this.menu.pos(), title, artist, ClientMusicState.page()));
    }

    private void changePage(int delta) {
        int next = Math.max(0, Math.min(ClientMusicState.pageCount() - 1, ClientMusicState.page() + delta));
        String title = this.titleSearch == null ? "" : this.titleSearch.getValue();
        String artist = this.artistSearch == null ? "" : this.artistSearch.getValue();
        PacketDistributor.sendToServer(new C2SLibraryQueryPayload(this.menu.pos(), title, artist, next));
    }

    private void createDisc() {
        if (this.selectedTrack != null) {
            PacketDistributor.sendToServer(new C2SDiscCreatePayload(this.menu.pos(), this.selectedTrack));
        }
    }

    private void deleteSelected() {
        if (this.selectedTrack != null) {
            PacketDistributor.sendToServer(new C2STrackDeletePayload(this.menu.pos(), this.selectedTrack));
        }
        this.confirmDelete = false;
        this.selectedTrack = null;
        rebuild();
        queryLibrary();
    }

    private void startUpload() {
        String title = this.titleBox == null ? "" : this.titleBox.getValue();
        String artist = this.artistBox == null ? "" : this.artistBox.getValue();
        ClientUpload.start(this.menu.pos(), title, artist);
    }

    private void fillEditBoxes() {
        MusicTrackSummary selected = selectedSummary();
        if (selected == null || this.editTitleBox == null) {
            return;
        }
        this.editTitleBox.setValue(selected.title());
        this.editArtistBox.setValue(selected.artist());
        this.editFileBox.setValue(selected.originalFileName());
    }

    private MusicTrackSummary selectedSummary() {
        if (this.selectedTrack == null) {
            return null;
        }
        for (MusicTrackSummary track : ClientMusicState.tracks()) {
            if (track.id().equals(this.selectedTrack)) {
                return track;
            }
        }
        return null;
    }

    private void saveEdit() {
        if (this.selectedTrack == null || this.editTitleBox == null) {
            return;
        }
        String titleQuery = this.titleSearch == null ? "" : this.titleSearch.getValue();
        String artistQuery = this.artistSearch == null ? "" : this.artistSearch.getValue();
        PacketDistributor.sendToServer(new C2STrackEditPayload(
                this.menu.pos(),
                this.selectedTrack,
                this.editTitleBox.getValue(),
                this.editArtistBox.getValue(),
                this.editFileBox.getValue(),
                titleQuery,
                artistQuery,
                ClientMusicState.page()
        ));
    }
}
