package com.coffin299.unifiedstorage.network;

import com.coffin299.unifiedstorage.data.NetworkSavedData;
import com.coffin299.unifiedstorage.networkpacket.S2CNetworkOverlayPayload;
import com.coffin299.unifiedstorage.storage.DoubleChestNormalizer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * アクセス可能なネットワークの登録チェスト色をクライアントへ送る。
 */
public final class NetworkOverlayService {
    private NetworkOverlayService() {
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, build(player));
    }

    public static void syncDimension(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            sync(player);
        }
    }

    public static void syncAll(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sync(player);
        }
    }

    private static S2CNetworkOverlayPayload build(ServerPlayer player) {
        ResourceLocation dimension = player.serverLevel().dimension().location();
        Map<BlockPos, Integer> unique = new LinkedHashMap<>();
        for (StorageNetwork network : NetworkSavedData.get(player.server).all()) {
            // 権限の無いネットワークは見せない
            if (!network.canAccess(player.getUUID())) {
                continue;
            }
            int color = network.color();
            for (StorageRecord record : network.storages().values()) {
                if (!record.dimension().equals(dimension)) {
                    continue;
                }
                addChestPositions(player.serverLevel(), record.pos(), color, unique);
            }
        }
        List<S2CNetworkOverlayPayload.Entry> entries = new ArrayList<>();
        for (Map.Entry<BlockPos, Integer> entry : unique.entrySet()) {
            entries.add(new S2CNetworkOverlayPayload.Entry(entry.getKey(), entry.getValue()));
        }
        return new S2CNetworkOverlayPayload(entries);
    }

    /**
     * チェストだけを対象にし、ダブルチェストは両側を塗る。
     */
    private static void addChestPositions(ServerLevel level, BlockPos pos, int color, Map<BlockPos, Integer> unique) {
        if (!level.hasChunkAt(pos)) {
            // 未ロードでも座標は送り、クライアント側で描画時に判定する
            unique.putIfAbsent(pos.immutable(), color);
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ChestBlock)) {
            return;
        }
        unique.putIfAbsent(pos.immutable(), color);
        if (DoubleChestNormalizer.isDoubleChest(level, pos)) {
            BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state));
            unique.putIfAbsent(other.immutable(), color);
        }
    }
}
