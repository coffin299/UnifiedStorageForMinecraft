package com.coffin299.unifiedstorage.storage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

/**
 * ダブルチェストの正規化座標を求める。
 * NeoForge はどちらの半分を問い合わせても 54 スロット結合ハンドラを返すため、
 * 登録キーは必ず片方に揃える。
 */
public final class DoubleChestNormalizer {
    private DoubleChestNormalizer() {
    }

    public static BlockPos canonicalPos(Level level, BlockPos pos) {
        // 未ロードなら座標をそのまま返す。呼び出し側で hasChunkAt 済みであること
        if (level == null || !level.hasChunkAt(pos)) {
            return pos;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ChestBlock)) {
            return pos;
        }
        ChestType type = state.getValue(ChestBlock.TYPE);
        // 単体チェストはその座標
        if (type == ChestType.SINGLE) {
            return pos;
        }
        Direction connected = ChestBlock.getConnectedDirection(state);
        BlockPos other = pos.relative(connected);
        // 左半分を正規座標にする
        if (type == ChestType.LEFT) {
            return pos;
        }
        return other;
    }

    public static boolean isDoubleChest(Level level, BlockPos pos) {
        if (level == null || !level.hasChunkAt(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ChestBlock)) {
            return false;
        }
        return state.getValue(ChestBlock.TYPE) != ChestType.SINGLE;
    }
}
