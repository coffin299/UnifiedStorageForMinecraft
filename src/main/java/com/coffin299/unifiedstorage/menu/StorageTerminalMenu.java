package com.coffin299.unifiedstorage.menu;

import com.coffin299.unifiedstorage.client.ControllerGuiLayout;
import com.coffin299.unifiedstorage.crafting.CraftingService;
import com.coffin299.unifiedstorage.network.NetworkLookup;
import com.coffin299.unifiedstorage.network.NetworkRuntime;
import com.coffin299.unifiedstorage.network.StorageNetwork;
import com.coffin299.unifiedstorage.networkpacket.ServerPayloadHandler;
import com.coffin299.unifiedstorage.registry.ModBlocks;
import com.coffin299.unifiedstorage.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;

import java.util.UUID;

/**
 * Controller 統合 GUI。仮想一覧と 3x3 クラフトを同じ Menu で扱う。
 */
public class StorageTerminalMenu extends AbstractContainerMenu {
    private final BlockPos pos;
    private final UUID networkId;
    private final ContainerLevelAccess access;
    private final ServerPayloadHandler.ViewState view = new ServerPayloadHandler.ViewState();
    private final TransientCraftingContainer craftSlots = new TransientCraftingContainer(this, 3, 3);
    private final ResultContainer resultSlots = new ResultContainer();
    private final Player player;

    public StorageTerminalMenu(int containerId, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInv, buf.readBlockPos(), buf.readUUID());
    }

    public StorageTerminalMenu(int containerId, Inventory playerInv, BlockPos pos, UUID networkId) {
        super(ModMenus.STORAGE_TERMINAL.get(), containerId);
        this.pos = pos;
        this.networkId = networkId;
        this.player = playerInv.player;
        this.access = playerInv.player.level().isClientSide
                ? ContainerLevelAccess.NULL
                : ContainerLevelAccess.create(playerInv.player.level(), pos);
        this.addSlot(new NetworkResultSlot(playerInv.player, this.craftSlots, this.resultSlots, 0, ControllerGuiLayout.RESULT_X, ControllerGuiLayout.resultY()));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                this.addSlot(new CraftSlot(
                        this.craftSlots,
                        col + row * 3,
                        ControllerGuiLayout.CRAFT_X + col * 18,
                        ControllerGuiLayout.craftY() + row * 18
                ));
            }
        }
        addPlayerInventory(playerInv);
        if (playerInv.player instanceof ServerPlayer serverPlayer) {
            StorageNetwork network = NetworkLookup.get(serverPlayer.server, networkId);
            if (network != null) {
                ServerPayloadHandler.sync(serverPlayer, network, this.view);
            }
        }
    }

    public BlockPos pos() {
        return this.pos;
    }

    @Override
    public net.minecraft.world.inventory.MenuType<?> getType() {
        // EMI が登録済み MenuType と照合できるよう、明示して返す
        return ModMenus.STORAGE_TERMINAL.get();
    }

    public UUID networkId() {
        return this.networkId;
    }

    public ServerPayloadHandler.ViewState view() {
        return this.view;
    }

    public TransientCraftingContainer craftSlots() {
        return this.craftSlots;
    }

    /**
     * 段数変更後にクラフト枠とプレイヤー枠の位置を合わせる。
     */
    public void relayout() {
        // 1.21 の Slot 座標は固定なので、位置を変えた枠を差し替える
        replaceSlot(0, new NetworkResultSlot(this.player, this.craftSlots, this.resultSlots, 0, ControllerGuiLayout.RESULT_X, ControllerGuiLayout.resultY()));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                replaceSlot(
                        1 + col + row * 3,
                        new CraftSlot(
                                this.craftSlots,
                                col + row * 3,
                                ControllerGuiLayout.CRAFT_X + col * 18,
                                ControllerGuiLayout.craftY() + row * 18
                        )
                );
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                replaceSlot(
                        10 + col + row * 9,
                        new Slot(
                                this.slots.get(10 + col + row * 9).container,
                                col + row * 9 + 9,
                                ControllerGuiLayout.INV_X + col * 18,
                                ControllerGuiLayout.invY() + row * 18
                        )
                );
            }
        }
        for (int col = 0; col < 9; col++) {
            replaceSlot(
                    37 + col,
                    new Slot(this.slots.get(37 + col).container, col, ControllerGuiLayout.INV_X + col * 18, ControllerGuiLayout.hotbarY())
            );
        }
    }

    private void replaceSlot(int menuIndex, Slot slot) {
        // 表示番号を維持したまま枠だけ入れ替える
        slot.index = menuIndex;
        this.slots.set(menuIndex, slot);
    }

    private void addPlayerInventory(Inventory playerInv) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(
                        playerInv,
                        col + row * 9 + 9,
                        ControllerGuiLayout.INV_X + col * 18,
                        ControllerGuiLayout.invY() + row * 18
                ));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, ControllerGuiLayout.INV_X + col * 18, ControllerGuiLayout.hotbarY()));
        }
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (this.player.level() instanceof ServerLevel level) {
            CraftingInput input = this.craftSlots.asCraftInput();
            ItemStack result = CraftingService.assemble(level, input);
            this.resultSlots.setItem(0, result);
        }
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player instanceof ServerPlayer serverPlayer) {
            // グリッド残りはネットワークへ戻し、無理ならプレイヤーへ
            for (int i = 0; i < this.craftSlots.getContainerSize(); i++) {
                ItemStack stack = this.craftSlots.removeItemNoUpdate(i);
                if (stack.isEmpty()) {
                    continue;
                }
                ItemStack leftover = NetworkRuntime.transfer().insert(serverPlayer.server, this.networkId, stack);
                if (!leftover.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(leftover);
                }
            }
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack original = slot.getItem().copy();
        if (index == 0) {
            // クラフト結果の Shift 取り出しはメインインベントリから入れる
            if (!this.moveItemStackTo(slot.getItem(), 10, 46, false)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(slot.getItem(), original);
        } else if (index >= 10) {
            if (!(player instanceof ServerPlayer serverPlayer)) {
                // クライアント予測ではスロットを動かさず、空を返してバニラの再試行ループを止める
                return ItemStack.EMPTY;
            }
            // Shift クリック前の個数を残し、収納できたかを判定する
            int before = slot.getItem().getCount();
            // Shift クリックはサーバー側の収納処理へ回す
            ServerPayloadHandler.insertFromMenu(serverPlayer, this.networkId, this.pos, slot.getContainerSlot());
            StorageNetwork network = NetworkLookup.get(serverPlayer.server, this.networkId);
            if (network != null) {
                ServerPayloadHandler.sync(serverPlayer, network, this.view);
            }
            // 1個も入らなければ空を返し、同じスロットへの無限再試行を止める
            if (slot.getItem().getCount() >= before) {
                return ItemStack.EMPTY;
            }
            // 一部でも入った場合は元スタックを返し、残りがあれば次の周回へ進める
            return original;
        } else if (!this.moveItemStackTo(slot.getItem(), 10, 46, false)) {
            return ItemStack.EMPTY;
        }
        if (slot.getItem().isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        if (player.level().isClientSide) {
            return true;
        }
        boolean near = AbstractContainerMenu.stillValid(this.access, player, ModBlocks.STORAGE_CONTROLLER.get())
                || AbstractContainerMenu.stillValid(this.access, player, ModBlocks.STORAGE_TERMINAL.get())
                || AbstractContainerMenu.stillValid(this.access, player, ModBlocks.CRAFTING_TERMINAL.get());
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return near;
        }
        if (!near) {
            boolean portable = false;
            for (ItemStack stack : player.getInventory().items) {
                if (stack.is(com.coffin299.unifiedstorage.registry.ModItems.PORTABLE_TERMINAL.get())
                        && this.networkId.equals(stack.get(com.coffin299.unifiedstorage.registry.ModDataComponents.PORTABLE_NETWORK.get()))) portable = true;
            }
            for (ItemStack stack : player.getInventory().offhand) {
                if (stack.is(com.coffin299.unifiedstorage.registry.ModItems.PORTABLE_TERMINAL.get())
                        && this.networkId.equals(stack.get(com.coffin299.unifiedstorage.registry.ModDataComponents.PORTABLE_NETWORK.get()))) portable = true;
            }
            if (!portable) return false;
        }
        StorageNetwork network = NetworkLookup.get(serverPlayer.server, this.networkId);
        return network != null && network.canAccess(player.getUUID());
    }

    /**
     * 一覧タブ以外ではクラフト枠を操作させない。
     */
    private final class CraftSlot extends Slot {
        private CraftSlot(TransientCraftingContainer container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean isActive() {
            if (StorageTerminalMenu.this.player.level().isClientSide) {
                return com.coffin299.unifiedstorage.client.ClientTerminalState.tab() == 0;
            }
            return true;
        }
    }

    /**
     * 結果取得時に材料消費と補充を行う。
     */
    private final class NetworkResultSlot extends ResultSlot {
        private NetworkResultSlot(Player player, TransientCraftingContainer craftSlots, ResultContainer result, int slot, int x, int y) {
            super(player, craftSlots, result, slot, x, y);
        }

        @Override
        public boolean isActive() {
            if (StorageTerminalMenu.this.player.level().isClientSide) {
                return com.coffin299.unifiedstorage.client.ClientTerminalState.tab() == 0;
            }
            return true;
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            if (player.level() instanceof ServerLevel level) {
                CraftingService.takeResult(level, StorageTerminalMenu.this.networkId, StorageTerminalMenu.this.craftSlots, player, true);
                StorageTerminalMenu.this.slotsChanged(StorageTerminalMenu.this.craftSlots);
            }
            super.onTake(player, stack);
        }
    }
}
