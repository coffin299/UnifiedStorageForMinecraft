package com.coffin299.unifiedstorage.storage;

import com.coffin299.unifiedstorage.data.NetworkSavedData;
import com.coffin299.unifiedstorage.network.NetworkOverlayService;
import com.coffin299.unifiedstorage.network.NetworkGraph;
import com.coffin299.unifiedstorage.network.NetworkRuntime;
import com.coffin299.unifiedstorage.network.StorageNetwork;
import com.coffin299.unifiedstorage.network.StorageRecord;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 破壊や置換で消えた登録ストレージを外し、置き直したブロックへ登録を残さない。
 */
public final class StorageLinkService {
    private StorageLinkService() {
    }

    /**
     * クリックしたストレージと、同じダブルチェスト側の登録を外す。
     * 選択中ネットワークに無ければ、操作できる別ネットワークの登録も外す。
     */
    public static boolean unlinkCovering(
            ServerLevel level,
            @Nullable StorageNetwork preferred,
            @Nullable UUID playerId,
            BlockPos pos
    ) {
        if (level == null || pos == null || level.getServer() == null) {
            return false;
        }
        Set<BlockPos> coverage = coverageOf(level, pos);
        boolean removed = false;
        // 先に選択中ネットワークから外し、残っていれば他ネットワークも見る
        if (preferred != null) {
            removed |= unlinkFromNetwork(level, preferred, coverage);
        }
        for (StorageNetwork network : NetworkSavedData.get(level.getServer()).all()) {
            if (preferred != null && network.id().equals(preferred.id())) {
                continue;
            }
            if (playerId != null && !network.canAccess(playerId)) {
                continue;
            }
            removed |= unlinkFromNetwork(level, network, coverage);
        }
        if (removed) {
            // 解除直後に全員の色表示を差し替える
            NetworkOverlayService.syncAll(level.getServer());
        }
        return removed;
    }

    /**
     * GUI の登録キーから、同じ箱の登録を外す。
     */
    public static boolean unlinkKey(ServerLevel level, StorageNetwork network, String key) {
        if (level == null || network == null || key == null || key.isBlank()) {
            return false;
        }
        StorageRecord record = network.storages().get(key);
        if (record == null) {
            return false;
        }
        // 同一所有者・同一名で論理統合されているネットワークも一括で解除する
        Set<BlockPos> coverage = coverageOf(level, record.pos());
        boolean removed = false;
        for (StorageNetwork member : NetworkSavedData.get(level.getServer()).all()) {
            if (NetworkGraph.sameIdentity(network, member)) {
                removed |= unlinkFromNetwork(level, member, coverage);
            }
        }
        if (removed) {
            NetworkOverlayService.syncAll(level.getServer());
        }
        return removed;
    }

    /**
     * これから壊れる座標を、まだ残っている登録ストレージから外す。
     */
    public static void onImminentBreak(ServerLevel level, BlockPos brokenPos) {
        if (level == null || brokenPos == null) {
            return;
        }
        // 破壊予定座標を除いて、残る登録先を決める
        reconcile(level, brokenPos.immutable(), true);
    }

    /**
     * 既に変わった座標の登録を、今あるブロックへ合わせる。
     */
    public static void onBlockChanged(ServerLevel level, BlockPos changedPos) {
        if (level == null || changedPos == null) {
            return;
        }
        // 変更後のワールド状態で登録を見直す
        reconcile(level, changedPos.immutable(), false);
    }

    /**
     * 読み込み済みで実体が無い登録を外す。ログイン時やオーバーレイ同期で使う。
     */
    public static boolean dropMissingLoaded(ServerLevel level) {
        if (level == null || level.getServer() == null) {
            return false;
        }
        ResourceLocation dimension = level.dimension().location();
        boolean changed = false;
        for (StorageNetwork network : NetworkSavedData.get(level.getServer()).all()) {
            // このディメンションの登録だけ対象にする
            List<StorageRecord> records = network.storageSnapshot();
            for (StorageRecord record : records) {
                if (!record.dimension().equals(dimension)) {
                    continue;
                }
                if (!level.hasChunkAt(record.pos())) {
                    // 未ロードは強制ロードせず、登録を残す
                    continue;
                }
                // 実体が無い登録は外す。同期は呼び出し側で行う
                if (reconcileRecord(level, network, record, null, false)) {
                    changed = true;
                }
            }
        }
        return changed;
    }

    private static void reconcile(ServerLevel level, BlockPos focus, boolean imminentBreak) {
        MinecraftServer server = level.getServer();
        if (server == null) {
            return;
        }
        ResourceLocation dimension = level.dimension().location();
        boolean changed = false;
        for (StorageNetwork network : NetworkSavedData.get(server).all()) {
            // 走査中の削除に備えてコピーする
            List<StorageRecord> records = network.storageSnapshot();
            for (StorageRecord record : records) {
                if (!record.dimension().equals(dimension)) {
                    continue;
                }
                if (!covers(level, record, focus, imminentBreak)) {
                    continue;
                }
                if (reconcileRecord(level, network, record, focus, imminentBreak)) {
                    changed = true;
                }
            }
        }
        if (changed) {
            NetworkOverlayService.syncDimension(level);
        }
    }

    /**
     * 1件の登録を、残っているストレージへ付け替えるか外す。
     */
    private static boolean reconcileRecord(
            ServerLevel level,
            StorageNetwork network,
            StorageRecord record,
            BlockPos focus,
            boolean imminentBreak
    ) {
        BlockPos stored = record.pos();
        // 登録座標の相方。ダブルチェスト以外は無い
        BlockPos partner = partnerPos(level, stored, focus, imminentBreak);
        boolean storedAlive = isAlive(level, stored, focus, imminentBreak);
        boolean partnerAlive = partner != null && isAlive(level, partner, focus, imminentBreak);
        if (storedAlive) {
            // 登録座標が残っていれば、相方が消えてもその座標のまま維持する
            return false;
        }
        if (partnerAlive) {
            // 登録座標だけ消えたので、残った相方へ登録を移す
            rebind(level, network, record, partner, imminentBreak);
            return true;
        }
        // 残るストレージが無いので登録を外す
        unlink(level.getServer(), network, record);
        return true;
    }

    private static boolean covers(ServerLevel level, StorageRecord record, BlockPos focus, boolean imminentBreak) {
        if (record.pos().equals(focus)) {
            return true;
        }
        BlockPos partner = partnerPos(level, record.pos(), focus, imminentBreak);
        // ダブルチェストの相方が壊れた場合も同じ登録を見直す
        return partner != null && partner.equals(focus);
    }

    private static boolean isAlive(ServerLevel level, BlockPos pos, BlockPos focus, boolean imminentBreak) {
        // これから壊れる座標は、今あっても無いものとして扱う
        if (imminentBreak && pos.equals(focus)) {
            return false;
        }
        if (!level.hasChunkAt(pos)) {
            // 未ロードは壊れたと決めつけない
            return true;
        }
        StorageAdapter adapter = StorageAdapterFactory.create(level, pos, null);
        return adapter != null && adapter.isValid();
    }

    private static BlockPos partnerPos(ServerLevel level, BlockPos stored, BlockPos focus, boolean imminentBreak) {
        if (!level.hasChunkAt(stored) && (focus == null || !stored.equals(focus) || !imminentBreak)) {
            return null;
        }
        BlockPos look = stored;
        if (!level.hasChunkAt(look)) {
            return null;
        }
        BlockState state = level.getBlockState(look);
        if (!(state.getBlock() instanceof ChestBlock) || !DoubleChestNormalizer.isDoubleChest(level, look)) {
            // 登録座標が単体なら、破壊予定の相方は見ない
            if (focus != null && !focus.equals(stored) && level.hasChunkAt(focus)) {
                BlockState focusState = level.getBlockState(focus);
                if (focusState.getBlock() instanceof ChestBlock && DoubleChestNormalizer.isDoubleChest(level, focus)) {
                    BlockPos other = focus.relative(ChestBlock.getConnectedDirection(focusState));
                    // 壊す側が相方で、登録座標と繋がっていれば相方として返す
                    if (other.equals(stored)) {
                        return focus.immutable();
                    }
                }
            }
            return null;
        }
        return stored.relative(ChestBlock.getConnectedDirection(state)).immutable();
    }

    private static void rebind(ServerLevel level, StorageNetwork network, StorageRecord record, BlockPos keep, boolean imminentBreak) {
        // 破壊前イベントでは壊れる側もまだワールド上にあるため、正規化すると
        // 消える側へ戻ってしまう。破壊予定時は残る側をそのまま登録する。
        BlockPos canonical = imminentBreak ? keep.immutable() : DoubleChestNormalizer.canonicalPos(level, keep);
        StorageRecord moved = new StorageRecord(
                record.dimension(),
                canonical,
                record.side(),
                record.priority(),
                record.filter()
        );
        // 名前の退避情報を新しい座標へ引き継ぐ
        moved.setOriginalCustomName(record.originalCustomName());
        moved.setNamedByNetwork(record.namedByNetwork());
        network.storages().remove(record.identityKey());
        network.storages().put(moved.identityKey(), moved);
        NetworkSavedData.get(level.getServer()).markDirty();
        NetworkRuntime.cache().markDirty(network.id());
        // 残った側へネットワーク名を付け直す
        StorageNameService.apply(level, network, moved);
    }

    private static void unlink(MinecraftServer server, StorageNetwork network, StorageRecord record) {
        // 壊れたブロックへ元の名前を戻す必要はない
        network.storages().remove(record.identityKey());
        NetworkSavedData.get(server).markDirty();
        NetworkRuntime.cache().markDirty(network.id());
    }

    private static boolean unlinkFromNetwork(ServerLevel level, StorageNetwork network, Set<BlockPos> coverage) {
        boolean removed = false;
        List<StorageRecord> records = network.storageSnapshot();
        for (StorageRecord record : records) {
            if (!record.dimension().equals(level.dimension().location())) {
                continue;
            }
            if (!coversAny(level, record, coverage)) {
                continue;
            }
            // 解除前に、ネットワーク名のままなら元の名前へ戻す
            StorageNameService.restore(level.getServer(), network, record);
            network.storages().remove(record.identityKey());
            removed = true;
        }
        if (removed) {
            NetworkSavedData.get(level.getServer()).markDirty();
            NetworkRuntime.cache().markDirty(network.id());
        }
        return removed;
    }

    private static boolean coversAny(ServerLevel level, StorageRecord record, Set<BlockPos> coverage) {
        if (coverage.contains(record.pos())) {
            return true;
        }
        // 登録座標の正規化先が、外す箱と同じなら同じストレージとみなす
        BlockPos canonical = DoubleChestNormalizer.canonicalPos(level, record.pos());
        return coverage.contains(canonical);
    }

    private static Set<BlockPos> coverageOf(ServerLevel level, BlockPos pos) {
        Set<BlockPos> coverage = new LinkedHashSet<>();
        BlockPos clicked = pos.immutable();
        coverage.add(clicked);
        if (!level.hasChunkAt(clicked)) {
            return coverage;
        }
        BlockPos canonical = DoubleChestNormalizer.canonicalPos(level, clicked).immutable();
        coverage.add(canonical);
        if (DoubleChestNormalizer.isDoubleChest(level, clicked)) {
            BlockState state = level.getBlockState(clicked);
            if (state.getBlock() instanceof ChestBlock) {
                // ダブルチェストは左右どちらに登録されていても同じ箱として外す
                coverage.add(clicked.relative(ChestBlock.getConnectedDirection(state)).immutable());
            }
        }
        return coverage;
    }
}
