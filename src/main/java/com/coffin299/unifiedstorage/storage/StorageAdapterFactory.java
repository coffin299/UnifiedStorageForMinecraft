package com.coffin299.unifiedstorage.storage;

import com.coffin299.unifiedstorage.blockentity.StorageControllerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * ロード済み座標からアダプタを作る。未ロードなら作らない。
 */
public final class StorageAdapterFactory {
    private StorageAdapterFactory() {
    }

    public static StorageStatus status(Level level, BlockPos pos) {
        // チャンク未ロードは UNLOADED。getBlockEntity しない
        if (level == null || !level.hasChunkAt(pos)) {
            return StorageStatus.UNLOADED;
        }
        StorageAdapter adapter = create(level, pos, null);
        if (adapter == null || !adapter.isValid()) {
            return StorageStatus.MISSING;
        }
        return StorageStatus.LOADED;
    }

    @Nullable
    public static StorageAdapter create(Level level, BlockPos pos, @Nullable Direction side) {
        // 強制ロード禁止
        if (level == null || !level.hasChunkAt(pos)) {
            return null;
        }
        // Controller 自身を通常ストレージとして扱うと搬入が循環するので除外する
        BlockEntity self = level.getBlockEntity(pos);
        if (self instanceof StorageControllerBlockEntity) {
            return null;
        }
        // 1.21.1 の正しい Capability 取得
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        if (handler == null && side != null) {
            // 面指定で取れなければ全面でもう一度試す
            handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        }
        if (handler != null) {
            return new ItemHandlerAdapter(handler);
        }
        // Capability が無い場合のみ Container
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof Container container) {
            return new ContainerAdapter(container);
        }
        return null;
    }
}
