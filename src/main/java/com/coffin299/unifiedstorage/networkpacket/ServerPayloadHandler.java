package com.coffin299.unifiedstorage.networkpacket;

import com.coffin299.unifiedstorage.blockentity.StorageInterfaceBlockEntity;
import com.coffin299.unifiedstorage.crafting.CraftingPattern;
import com.coffin299.unifiedstorage.crafting.CraftingService;
import com.coffin299.unifiedstorage.data.NetworkSavedData;
import com.coffin299.unifiedstorage.filter.StorageFilter;
import com.coffin299.unifiedstorage.menu.CraftingTerminalMenu;
import com.coffin299.unifiedstorage.menu.StorageTerminalMenu;
import com.coffin299.unifiedstorage.network.NetworkColor;
import com.coffin299.unifiedstorage.network.NetworkGraph;
import com.coffin299.unifiedstorage.network.NetworkLookup;
import com.coffin299.unifiedstorage.network.NetworkOverlayService;
import com.coffin299.unifiedstorage.network.NetworkRuntime;
import com.coffin299.unifiedstorage.network.StorageNetwork;
import com.coffin299.unifiedstorage.network.StorageRecord;
import com.coffin299.unifiedstorage.storage.ItemStackKey;
import com.coffin299.unifiedstorage.storage.StorageAdapter;
import com.coffin299.unifiedstorage.storage.StorageAdapterFactory;
import com.coffin299.unifiedstorage.storage.StorageLinkService;
import com.coffin299.unifiedstorage.storage.StorageNameService;
import com.coffin299.unifiedstorage.storage.StorageStatus;
import com.coffin299.unifiedstorage.storage.VirtualInventoryCache;
import com.coffin299.unifiedstorage.storage.VirtualInventoryEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * サーバー側で全操作を検証する。
 */
public final class ServerPayloadHandler {
    private ServerPayloadHandler() {
    }

    public static void handle(C2STerminalPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if (!(player instanceof ServerPlayer serverPlayer)) {
                return;
            }
            StorageNetwork network = NetworkLookup.get(serverPlayer.server, payload.networkId());
            if (network == null) {
                return;
            }
            if (!network.canAccess(serverPlayer.getUUID())) {
                serverPlayer.displayClientMessage(Component.translatable("message.unifiedstorage.denied"), true);
                return;
            }
            if (!isNear(serverPlayer, payload.pos()) && !hasPortableTerminal(serverPlayer, network.id())) {
                return;
            }
            apply(serverPlayer, network, payload);
            sync(serverPlayer, network, viewOf(serverPlayer));
        });
    }

    private static boolean isNear(ServerPlayer player, BlockPos pos) {
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }

    private static boolean hasPortableTerminal(ServerPlayer player, UUID networkId) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(com.coffin299.unifiedstorage.registry.ModItems.PORTABLE_TERMINAL.get())
                    && networkId.equals(stack.get(com.coffin299.unifiedstorage.registry.ModDataComponents.PORTABLE_NETWORK.get()))) return true;
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (stack.is(com.coffin299.unifiedstorage.registry.ModItems.PORTABLE_TERMINAL.get())
                    && networkId.equals(stack.get(com.coffin299.unifiedstorage.registry.ModDataComponents.PORTABLE_NETWORK.get()))) return true;
        }
        return false;
    }

    private static ViewState viewOf(ServerPlayer player) {
        if (player.containerMenu instanceof StorageTerminalMenu menu) {
            return menu.view();
        }
        if (player.containerMenu instanceof CraftingTerminalMenu menu) {
            return menu.view();
        }
        return new ViewState();
    }

    private static void apply(ServerPlayer player, StorageNetwork network, C2STerminalPayload payload) {
        ViewState view = viewOf(player);
        switch (payload.action()) {
            case REQUEST_SYNC -> {
            }
            case SET_PAGE -> view.page = Math.max(0, payload.intValue());
            case SET_SEARCH -> {
                view.search = payload.text();
                view.page = 0;
            }
            case SET_SORT -> {
                view.sort = SortMode.values()[Math.floorMod(payload.intValue(), SortMode.values().length)];
                view.page = 0;
            }
            case SET_VIEW_FILTER -> {
                view.filter = ViewFilter.values()[Math.floorMod(payload.intValue(), ViewFilter.values().length)];
                view.page = 0;
            }
            case EXTRACT_STACK -> extract(player, network, payload.key(), stackSize(payload.key()));
            case EXTRACT_ONE -> extract(player, network, payload.key(), 1);
            // Shift 抽出は 1 スタック、最大 64 個まで
            case EXTRACT_ALL -> extract(player, network, payload.key(), shiftExtractAmount(payload.key()));
            case INSERT_SLOT -> insertSlot(player, network, payload.index());
            case INSERT_ALL -> insertAll(player, network);
            case UNLINK_STORAGE -> unlink(player, network, payload);
            case SET_PRIORITY -> setPriority(player.server, network, payload);
            case RENAME -> rename(player, network, payload);
            case TOGGLE_PUBLIC -> {
                if (network.owner().equals(player.getUUID())) {
                    boolean accessible = !network.publiclyAccessible();
                    for (UUID id : NetworkGraph.reachable(NetworkSavedData.get(player.server), network.id())) {
                        StorageNetwork member = NetworkLookup.get(player.server, id);
                        if (member != null && NetworkGraph.sameIdentity(network, member)) member.setPubliclyAccessible(accessible);
                    }
                    NetworkSavedData.get(player.server).markDirty();
                    NetworkOverlayService.syncAll(player.server);
                }
            }
            case DISCONNECT -> {
                if (network.owner().equals(player.getUUID()) && payload.index() >= 0 && payload.index() < network.connections().size()) {
                    UUID other = network.connections().get(payload.index());
                    NetworkGraph.disconnect(NetworkSavedData.get(player.server), network.id(), other);
                }
            }
            case OPEN_CRAFT -> openCraft(player, payload.pos());
            // 保存ボタンは廃止したので、古い操作は無視する
            case SAVE_PATTERN -> {
            }
            case CRAFT_PATTERN -> craftPattern(player, network, payload.index());
            case DELETE_PATTERN -> {
                if (payload.index() >= 0 && payload.index() < network.patterns().size()) {
                    network.patterns().remove(payload.index());
                    NetworkSavedData.get(player.server).markDirty();
                }
            }
            case SET_STORAGE_FILTER -> setFilter(player.server, network, payload);
            case SET_INTERFACE -> setInterface(player, payload);
            case SET_COLOR -> setColor(player, network, payload);
            case SET_ROWS -> view.rows = Math.max(2, Math.min(9, payload.intValue()));
            case EMI_FILL -> fillEmiRecipe(player, network, payload);
        }
    }

    private static void fillEmiRecipe(ServerPlayer player, StorageNetwork network, C2STerminalPayload payload) {
        net.minecraft.world.inventory.TransientCraftingContainer grid;
        if (player.containerMenu instanceof StorageTerminalMenu menu
                && menu.networkId().equals(network.id()) && menu.pos().equals(payload.pos())) {
            grid = menu.craftSlots();
        } else if (player.containerMenu instanceof CraftingTerminalMenu menu
                && menu.networkId().equals(network.id()) && menu.pos().equals(payload.pos())) {
            grid = menu.craftSlots();
        } else {
            return;
        }
        if (!CraftingService.fillFromEmiRecipe(player.serverLevel(), network, payload.text(), grid, player)) {
            player.displayClientMessage(Component.translatable("message.unifiedstorage.craft.missing"), true);
            return;
        }
        if (player.containerMenu instanceof StorageTerminalMenu menu) menu.slotsChanged(grid);
        if (player.containerMenu instanceof CraftingTerminalMenu menu) menu.slotsChanged(grid);
    }

    private static void rename(ServerPlayer player, StorageNetwork network, C2STerminalPayload payload) {
        // 名前変更はオーナーだけ
        if (!network.owner().equals(player.getUUID())) {
            player.displayClientMessage(Component.translatable("message.unifiedstorage.denied"), true);
            return;
        }
        String name = payload.text() == null ? "" : payload.text().trim();
        if (name.isEmpty() || name.length() > 32) {
            player.displayClientMessage(Component.translatable("message.unifiedstorage.rename.invalid"), true);
            return;
        }
        List<StorageNetwork> sameName = NetworkSavedData.get(player.server).all().stream()
                .filter(other -> !other.id().equals(network.id()) && other.name().equalsIgnoreCase(name))
                .toList();
        if (sameName.stream().anyMatch(other -> !other.owner().equals(network.owner()))) {
            player.displayClientMessage(Component.translatable("message.unifiedstorage.rename.taken", name), true);
            return;
        }
        StorageNetwork identity = sameName.stream().findFirst().orElse(null);
        network.setName(name);
        if (identity != null) {
            network.setColor(identity.color());
            network.setPubliclyAccessible(identity.publiclyAccessible());
        }
        List<com.coffin299.unifiedstorage.crafting.CraftingPattern> mergedPatterns = new ArrayList<>();
        for (StorageNetwork candidate : NetworkSavedData.get(player.server).all()) {
            if (!candidate.owner().equals(network.owner()) || !candidate.name().equalsIgnoreCase(name)) continue;
            for (var pattern : candidate.patterns()) {
                boolean exists = mergedPatterns.stream().anyMatch(existing -> existing.recipeId().equals(pattern.recipeId())
                        && existing.name().equalsIgnoreCase(pattern.name()));
                if (!exists) mergedPatterns.add(pattern);
            }
        }
        NetworkSavedData.get(player.server).markDirty();
        // 同名で統合された全メンバーのストレージ表示名も揃える
        for (UUID id : NetworkGraph.reachable(NetworkSavedData.get(player.server), network.id())) {
            StorageNetwork member = NetworkLookup.get(player.server, id);
            if (member == null || !NetworkGraph.sameIdentity(network, member)) continue;
            if (identity != null) {
                member.setColor(identity.color());
                member.setPubliclyAccessible(identity.publiclyAccessible());
            }
            member.patterns().clear();
            member.patterns().addAll(mergedPatterns);
            StorageNameService.applyNetwork(player.server, member);
        }
        NetworkRuntime.cache().markAllDirty();
        NetworkOverlayService.syncAll(player.server);
        player.displayClientMessage(Component.translatable("message.unifiedstorage.rename.ok", name), true);
    }

    private static void setColor(ServerPlayer player, StorageNetwork network, C2STerminalPayload payload) {
        // 色変更はオーナーだけ
        if (!network.owner().equals(player.getUUID())) {
            return;
        }
        Integer parsed = NetworkColor.parseHex(payload.text());
        // HEX 文字列があればそれを優先し、なければ数値を使う
        int color = parsed != null ? parsed : payload.intValue();
        for (UUID id : NetworkGraph.reachable(NetworkSavedData.get(player.server), network.id())) {
            StorageNetwork member = NetworkLookup.get(player.server, id);
            if (member != null && NetworkGraph.sameIdentity(network, member)) member.setColor(color);
        }
        NetworkSavedData.get(player.server).markDirty();
        NetworkOverlayService.syncAll(player.server);
    }

    private static int stackSize(ItemStackKey key) {
        if (key == null) {
            return 0;
        }
        return key.prototype().getMaxStackSize();
    }

    private static int shiftExtractAmount(ItemStackKey key) {
        // 64 個を超える Mod スタックでも、Shift では 64 個までに抑える
        return Math.min(64, stackSize(key));
    }

    private static void extract(ServerPlayer player, StorageNetwork network, ItemStackKey key, int amount) {
        if (key == null || amount <= 0) {
            return;
        }
        ItemStack extracted = NetworkRuntime.transfer().extract(player.server, network.id(), key, amount);
        if (extracted.isEmpty()) {
            return;
        }
        ItemStack leftover = extracted.copy();
        // ホットバーではなくメインインベントリへ入れる
        addToMainInventory(player, leftover);
        if (!leftover.isEmpty()) {
            // 入りきらなければ戻す
            NetworkRuntime.transfer().insert(player.server, network.id(), leftover);
        }
    }

    /**
     * メインインベントリ（スロット 9-35）だけへ入れる。ホットバーは使わない。
     */
    private static void addToMainInventory(ServerPlayer player, ItemStack stack) {
        // 先に同じアイテムの余り枠へ足す
        for (int slot = 9; slot < 36 && !stack.isEmpty(); slot++) {
            ItemStack existing = player.getInventory().getItem(slot);
            if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, stack)) {
                continue;
            }
            int space = existing.getMaxStackSize() - existing.getCount();
            if (space <= 0) {
                continue;
            }
            int moved = Math.min(space, stack.getCount());
            existing.grow(moved);
            stack.shrink(moved);
            player.getInventory().setItem(slot, existing);
        }
        // 空き枠へ置く
        for (int slot = 9; slot < 36 && !stack.isEmpty(); slot++) {
            if (!player.getInventory().getItem(slot).isEmpty()) {
                continue;
            }
            player.getInventory().setItem(slot, stack.copy());
            stack.setCount(0);
        }
        player.getInventory().setChanged();
    }

    /**
     * Menu の Shift クリックから呼ぶ収納入口。
     */
    public static void insertFromMenu(ServerPlayer player, UUID networkId, BlockPos pos, int slot) {
        StorageNetwork network = NetworkLookup.get(player.server, networkId);
        if (network == null || !network.canAccess(player.getUUID()) || (!isNear(player, pos) && !hasPortableTerminal(player, network.id()))) {
            return;
        }
        insertSlot(player, network, slot);
    }

    private static void insertSlot(ServerPlayer player, StorageNetwork network, int slot) {
        if (slot < 0 || slot >= player.getInventory().getContainerSize()) {
            return;
        }
        ItemStack stack = player.getInventory().getItem(slot);
        if (stack.isEmpty()) {
            return;
        }
        ItemStack leftover = NetworkRuntime.transfer().insert(player.server, network.id(), stack.copy());
        player.getInventory().setItem(slot, leftover);
    }

    private static void insertAll(ServerPlayer player, StorageNetwork network) {
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            insertSlot(player, network, i);
        }
    }

    private static void unlink(ServerPlayer player, StorageNetwork network, C2STerminalPayload payload) {
        if (payload.text() == null || payload.text().isBlank()) {
            return;
        }
        StorageRecord removed = network.storages().get(payload.text());
        if (removed != null) {
            // GUI 解除でも、同じ箱の別登録まで外して色を残さない
            StorageLinkService.unlinkKey(player.serverLevel(), network, payload.text());
        }
        NetworkRuntime.cache().markDirty(network.id());
        NetworkSavedData.get(player.server).markDirty();
        NetworkOverlayService.syncAll(player.server);
    }

    private static void setPriority(net.minecraft.server.MinecraftServer server, StorageNetwork network, C2STerminalPayload payload) {
        for (StorageNetwork member : NetworkSavedData.get(server).all()) {
            if (!NetworkGraph.sameIdentity(network, member)) continue;
            StorageRecord record = member.storages().get(payload.text());
            if (record != null) record.setPriority(payload.intValue());
        }
    }

    private static void setFilter(net.minecraft.server.MinecraftServer server, StorageNetwork network, C2STerminalPayload payload) {
        StorageRecord record = null;
        for (StorageNetwork member : NetworkSavedData.get(server).all()) {
            if (NetworkGraph.sameIdentity(network, member) && member.storages().containsKey(payload.text())) {
                record = member.storages().get(payload.text());
                break;
            }
        }
        if (record != null && payload.filter() != null) {
            StorageFilter incoming = payload.filter();
            StorageFilter current = record.filter();
            current.allowItems().clear();
            current.allowItems().addAll(incoming.allowItems());
            current.denyItems().clear();
            current.denyItems().addAll(incoming.denyItems());
            current.allowTags().clear();
            current.allowTags().addAll(incoming.allowTags());
            current.denyTags().clear();
            current.denyTags().addAll(incoming.denyTags());
            current.allowMods().clear();
            current.allowMods().addAll(incoming.allowMods());
            current.denyMods().clear();
            current.denyMods().addAll(incoming.denyMods());
            current.setMaxCount(incoming.maxCount());
            current.setMinCount(incoming.minCount());
            current.setApplyOnExtract(incoming.applyOnExtract());
        }
        if (record != null && payload.filter() != null) {
            for (StorageNetwork member : NetworkSavedData.get(server).all()) {
                if (!NetworkGraph.sameIdentity(network, member)) continue;
                StorageRecord duplicate = member.storages().get(payload.text());
                if (duplicate == null || duplicate == record) continue;
                StorageFilter copy = StorageFilter.load(record.filter().save());
                duplicate.filter().allowItems().clear(); duplicate.filter().allowItems().addAll(copy.allowItems());
                duplicate.filter().denyItems().clear(); duplicate.filter().denyItems().addAll(copy.denyItems());
                duplicate.filter().allowTags().clear(); duplicate.filter().allowTags().addAll(copy.allowTags());
                duplicate.filter().denyTags().clear(); duplicate.filter().denyTags().addAll(copy.denyTags());
                duplicate.filter().allowMods().clear(); duplicate.filter().allowMods().addAll(copy.allowMods());
                duplicate.filter().denyMods().clear(); duplicate.filter().denyMods().addAll(copy.denyMods());
                duplicate.filter().setMaxCount(copy.maxCount());
                duplicate.filter().setMinCount(copy.minCount());
                duplicate.filter().setApplyOnExtract(copy.applyOnExtract());
            }
        }
    }

    private static void openCraft(ServerPlayer player, BlockPos pos) {
        StorageNetwork network = NetworkLookup.findByAnyDevice(player.server, player.serverLevel().dimension().location(), pos);
        if (network == null) {
            player.displayClientMessage(Component.translatable("message.unifiedstorage.linker.missing_network"), true);
            return;
        }
        player.openMenu(
                new net.minecraft.world.SimpleMenuProvider(
                        (id, inv, p) -> new StorageTerminalMenu(id, inv, pos, network.id()),
                        Component.translatable("block.unifiedstorage.storage_controller")
                ),
                buf -> {
                    buf.writeBlockPos(pos);
                    buf.writeUUID(network.id());
                }
        );
    }

    private static void craftPattern(ServerPlayer player, StorageNetwork network, int index) {
        if (index < 0 || index >= network.patterns().size()) {
            return;
        }
        CraftingPattern pattern = network.patterns().get(index);
        ItemStack result = CraftingService.craftOnce(
                player.serverLevel(),
                network,
                CraftingService.inputFromPattern(pattern),
                player
        );
        if (result.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.unifiedstorage.craft.missing"), true);
            return;
        }
        ItemStack leftover = NetworkRuntime.transfer().insert(player.server, network.id(), result);
        if (!leftover.isEmpty()) {
            player.getInventory().placeItemBackInInventory(leftover);
        }
    }

    private static void setInterface(ServerPlayer player, C2STerminalPayload payload) {
        if (!(player.level().getBlockEntity(payload.pos()) instanceof StorageInterfaceBlockEntity iface)) {
            return;
        }
        switch (payload.text()) {
            case "redstone" -> iface.setRedstoneMode(iface.redstoneMode().next());
            case "mode" -> iface.setMode(iface.mode().next());
            case "speed" -> iface.setSpeed(payload.intValue());
            case "amount" -> iface.setExtractAmount(payload.intValue());
            case "priority" -> iface.setPriority(payload.intValue());
            default -> {
            }
        }
        if (payload.filter() != null) {
            if (payload.intValue() == 1) {
                copyFilter(iface.extractFilter(), payload.filter());
            } else {
                copyFilter(iface.insertFilter(), payload.filter());
            }
        }
        if (payload.key() != null) {
            iface.setExtractTarget(payload.key().prototype());
        }
    }

    private static void copyFilter(StorageFilter target, StorageFilter incoming) {
        target.allowItems().clear();
        target.allowItems().addAll(incoming.allowItems());
        target.denyItems().clear();
        target.denyItems().addAll(incoming.denyItems());
        target.setMaxCount(incoming.maxCount());
        target.setMinCount(incoming.minCount());
        target.setApplyOnExtract(incoming.applyOnExtract());
    }

    public static void sync(ServerPlayer player, StorageNetwork network, ViewState view) {
        VirtualInventoryCache.Snapshot snapshot = NetworkRuntime.cache().getOrRebuild(player.server, network.id(), false);
        List<VirtualInventoryEntry> filtered = new ArrayList<>();
        for (VirtualInventoryEntry entry : snapshot.entries) {
            ItemStack stack = entry.key().prototype();
            if (!view.filter.matches(stack, view.modFilter, view.tagFilter)) {
                continue;
            }
            // 日本語名はクライアント言語でしか確定しないので、検索は画面側で行う
            filtered.add(entry);
        }
        filtered.sort(comparator(view.sort));
        int cols = 9;
        int totalRows = Math.max(1, (filtered.size() + cols - 1) / cols);
        int pageCount = totalRows;
        List<S2CTerminalSyncPayload.SyncedEntry> pageEntries = new ArrayList<>();
        // 検索用に、表示フィルター後の全件をクライアントへ渡す
        for (VirtualInventoryEntry entry : filtered) {
            pageEntries.add(new S2CTerminalSyncPayload.SyncedEntry(entry.key(), entry.count()));
        }
        List<S2CTerminalSyncPayload.SyncedStorage> storages = new ArrayList<>();
        for (StorageRecord record : network.storages().values()) {
            S2CTerminalSyncPayload.SyncedStorage synced = new S2CTerminalSyncPayload.SyncedStorage();
            synced.dimension = record.dimension().toString();
            synced.pos = record.pos();
            synced.priority = record.priority();
            synced.status = snapshot.storageStatus.getOrDefault(record.identityKey(), StorageStatus.UNLOADED);
            synced.filter = record.filter();
            ServerLevel level = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, record.dimension()));
            if (synced.status == StorageStatus.LOADED) {
                StorageAdapter adapter = StorageAdapterFactory.create(level, record.pos(), record.side());
                if (adapter != null) {
                    synced.slots = adapter.getSlots();
                    int used = 0;
                    for (int i = 0; i < adapter.getSlots(); i++) {
                        if (!adapter.getStackInSlot(i).isEmpty()) {
                            used++;
                        }
                    }
                    synced.used = used;
                }
            }
            storages.add(synced);
        }
        String ownerName = player.server.getProfileCache() != null
                ? player.server.getProfileCache().get(network.owner()).map(p -> p.getName()).orElse(network.owner().toString())
                : network.owner().toString();
        S2CTerminalSyncPayload payload = new S2CTerminalSyncPayload(
                network.id(),
                network.name(),
                network.publiclyAccessible(),
                ownerName,
                0,
                pageCount,
                snapshot.stats.registeredStorages,
                snapshot.stats.itemTypes,
                pageEntries,
                storages,
                new ArrayList<>(network.connections()),
                new ArrayList<>(network.patterns()),
                snapshot.stats.copy(),
                "",
                network.color()
        );
        PacketDistributor.sendToPlayer(player, payload);
    }

    private static Comparator<VirtualInventoryEntry> comparator(SortMode sort) {
        return switch (sort) {
            case NAME_ASC -> Comparator.comparing(e -> e.key().prototype().getHoverName().getString(), String.CASE_INSENSITIVE_ORDER);
            case NAME_DESC -> Comparator.comparing((VirtualInventoryEntry e) -> e.key().prototype().getHoverName().getString(), String.CASE_INSENSITIVE_ORDER).reversed();
            case COUNT_ASC -> Comparator.comparingLong(VirtualInventoryEntry::count);
            case COUNT_DESC -> Comparator.comparingLong(VirtualInventoryEntry::count).reversed();
            case MOD_ID -> Comparator.comparing(e -> BuiltInRegistries.ITEM.getKey(e.key().prototype().getItem()).toString());
        };
    }

    public static final class ViewState {
        public int page;
        // クライアントが表示している一覧の段数
        public int rows = 6;
        public String search = "";
        public SortMode sort = SortMode.NAME_ASC;
        public ViewFilter filter = ViewFilter.ALL;
        public String modFilter = "";
        public String tagFilter = "";
    }
}
