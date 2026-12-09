package com.coffin299.unifiedstorage.storage;

import com.coffin299.unifiedstorage.data.NetworkSavedData;
import com.coffin299.unifiedstorage.network.StorageNetwork;
import com.coffin299.unifiedstorage.network.StorageRecord;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 登録ストレージの表示名をネットワーク名へ合わせる。
 */
public final class StorageNameService {
    private StorageNameService() {
    }

    /**
     * 登録時に元の名前を残し、ネットワーク名を付ける。
     */
    public static void apply(ServerLevel level, StorageNetwork network, StorageRecord record) {
        // 未ロードではブロック実体を触れない
        if (level == null || !level.hasChunkAt(record.pos())) {
            return;
        }
        if (!record.namedByNetwork()) {
            // 初回だけ、今付いている名前を退避する
            record.setOriginalCustomName(readCustomName(level, record.pos()));
            record.setNamedByNetwork(true);
        }
        writeNetworkName(level, record.pos(), network.name());
    }

    /**
     * 登録解除時に、ネットワーク名のままなら元の名前へ戻す。
     */
    public static void restore(MinecraftServer server, StorageNetwork network, StorageRecord record) {
        ServerLevel level = levelOf(server, record);
        if (level == null || !level.hasChunkAt(record.pos())) {
            return;
        }
        if (!record.namedByNetwork()) {
            return;
        }
        String current = readCustomName(level, record.pos());
        // プレイヤーが別の名前へ変えていれば、その名前を残す
        if (current != null && !current.isBlank() && !current.equals(network.name())) {
            return;
        }
        writeCustomName(level, record.pos(), record.originalCustomName());
    }

    /**
     * ネットワーク名変更後、読み込み済みストレージの名前を揃える。
     */
    public static void applyNetwork(MinecraftServer server, StorageNetwork network) {
        if (!server.isSameThread()) {
            server.execute(() -> applyNetwork(server, network));
            return;
        }
        for (StorageRecord record : network.storageSnapshot()) {
            ServerLevel level = levelOf(server, record);
            if (level != null) {
                apply(level, network, record);
            }
        }
        NetworkSavedData.get(server).markDirty();
    }

    /**
     * ログインや次元移動時に、読み込み済みチャンクの名前を揃える。
     */
    public static void applyLoaded(ServerLevel level) {
        MinecraftServer server = level.getServer();
        if (!server.isSameThread()) {
            server.execute(() -> applyLoaded(level));
            return;
        }
        for (StorageNetwork network : NetworkSavedData.get(level.getServer()).all()) {
            for (StorageRecord record : network.storageSnapshot()) {
                if (!record.dimension().equals(level.dimension().location())) {
                    continue;
                }
                if (level.hasChunkAt(record.pos())) {
                    apply(level, network, record);
                }
            }
        }
        NetworkSavedData.get(level.getServer()).markDirty();
    }

    /**
     * チャンク読み込み時に、そのチャンク内の登録ストレージへ名前を付ける。
     */
    public static void applyChunk(ServerLevel level, ChunkPos chunkPos) {
        MinecraftServer server = level.getServer();
        if (!server.isSameThread()) {
            ChunkPos immutablePos = new ChunkPos(chunkPos.x, chunkPos.z);
            server.execute(() -> applyChunk(level, immutablePos));
            return;
        }
        boolean changed = false;
        for (StorageNetwork network : NetworkSavedData.get(level.getServer()).all()) {
            for (StorageRecord record : network.storageSnapshot()) {
                if (!record.dimension().equals(level.dimension().location())) {
                    continue;
                }
                if (!new ChunkPos(record.pos()).equals(chunkPos)) {
                    continue;
                }
                apply(level, network, record);
                changed = true;
            }
        }
        if (changed) {
            NetworkSavedData.get(level.getServer()).markDirty();
        }
    }

    @Nullable
    private static ServerLevel levelOf(MinecraftServer server, StorageRecord record) {
        return server.getLevel(ResourceKey.create(Registries.DIMENSION, record.dimension()));
    }

    @Nullable
    private static String readCustomName(ServerLevel level, BlockPos pos) {
        BaseContainerBlockEntity container = namedContainer(level, pos);
        if (container == null || container.getCustomName() == null) {
            // ダブルチェストは反対側の名前も見る
            BlockPos other = otherHalf(level, pos);
            if (other != null) {
                BaseContainerBlockEntity otherContainer = namedContainer(level, other);
                if (otherContainer != null && otherContainer.getCustomName() != null) {
                    return otherContainer.getCustomName().getString();
                }
            }
            return null;
        }
        return container.getCustomName().getString();
    }

    private static void writeNetworkName(ServerLevel level, BlockPos pos, String name) {
        writeCustomName(level, pos, name);
    }

    private static void writeCustomName(ServerLevel level, BlockPos pos, @Nullable String name) {
        writeOne(level, pos, name);
        BlockPos other = otherHalf(level, pos);
        if (other != null) {
            // ダブルチェストは左右とも同じ名前にする
            writeOne(level, other, name);
        }
    }

    private static void writeOne(ServerLevel level, BlockPos pos, @Nullable String name) {
        BaseContainerBlockEntity container = namedContainer(level, pos);
        if (container == null) {
            return;
        }
        // 1.21 の名前はデータコンポーネントで付け外しする
        setDisplayName(container, name);
        container.setChanged();
        BlockState state = level.getBlockState(pos);
        level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
    }

    /**
     * コンテナの表示名を付ける。空なら名前を外す。
     */
    public static void setDisplayName(BaseContainerBlockEntity container, @Nullable String name) {
        // ワールド未設定なら名前も中身も触れない
        if (container.getLevel() == null) {
            return;
        }
        HolderLookup.Provider registries = container.getLevel().registryAccess();
        // applyComponents は CONTAINER が空扱いになり中身が消えるので、NBT の名前だけ差し替える
        List<ItemStack> kept = snapshot(container);
        CompoundTag tag = container.saveWithFullMetadata(registries);
        if (name == null || name.isBlank()) {
            // 元の名前が無ければカスタム名を外す
            tag.remove("CustomName");
        } else {
            // ネットワーク名や復元名を CustomName として書く
            tag.putString("CustomName", Component.Serializer.toJson(Component.literal(name), registries));
        }
        container.loadWithComponents(tag, registries);
        // 読み直しで欠けた場合に備え、退避した中身を戻す
        restoreSnapshot(container, kept);
    }

    private static List<ItemStack> snapshot(BaseContainerBlockEntity container) {
        List<ItemStack> kept = new ArrayList<>();
        // 名前変更前のスロット内容をコピーする
        for (int i = 0; i < container.getContainerSize(); i++) {
            kept.add(container.getItem(i).copy());
        }
        return kept;
    }

    private static void restoreSnapshot(BaseContainerBlockEntity container, List<ItemStack> kept) {
        // スロット数が変わっていれば触らない
        if (kept.size() != container.getContainerSize()) {
            return;
        }
        for (int i = 0; i < kept.size(); i++) {
            ItemStack current = container.getItem(i);
            ItemStack expected = kept.get(i);
            // 同じ内容なら書き戻さない
            if (ItemStack.matches(current, expected)) {
                continue;
            }
            container.setItem(i, expected.copy());
        }
    }

    @Nullable
    private static BaseContainerBlockEntity namedContainer(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) {
            return null;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        // 名前を持てるのはコンテナ系ブロックだけ
        return blockEntity instanceof BaseContainerBlockEntity container ? container : null;
    }

    @Nullable
    private static BlockPos otherHalf(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos) || !DoubleChestNormalizer.isDoubleChest(level, pos)) {
            return null;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ChestBlock)) {
            return null;
        }
        return pos.relative(ChestBlock.getConnectedDirection(state));
    }
}
