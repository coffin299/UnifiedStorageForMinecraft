package com.coffin299.unifiedstorage.network;

import com.coffin299.unifiedstorage.data.NetworkSavedData;
import com.coffin299.unifiedstorage.networkpacket.S2CNetworkOverlayPayload;
import com.coffin299.unifiedstorage.storage.DoubleChestNormalizer;
import com.coffin299.unifiedstorage.storage.StorageAdapterFactory;
import com.coffin299.unifiedstorage.storage.StorageLinkService;
import com.coffin299.unifiedstorage.storage.StorageStatus;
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
        // 消えた登録を先に外し、置き直したチェストへ色を送らない
        StorageLinkService.dropMissingLoaded(player.serverLevel());
        ResourceLocation dimension = player.serverLevel().dimension().location();
        Map<BlockPos, Integer> unique = new LinkedHashMap<>();
        // 照準表示用。先に入れた所属を優先する
        Map<BlockPos, S2CNetworkOverlayPayload.Membership> memberships = new LinkedHashMap<>();
        for (StorageNetwork network : NetworkSavedData.get(player.server).all()) {
            // 権限の無いネットワークは見せない
            if (!network.canAccess(player.getUUID())) {
                continue;
            }
            int color = network.color();
            String name = network.name();
            if (network.dimension().equals(dimension)) {
                // Controller 自身の所属も照準で出す
                memberships.putIfAbsent(
                        network.controllerPos().immutable(),
                        new S2CNetworkOverlayPayload.Membership(network.controllerPos().immutable(), name, color)
                );
            }
            for (StorageRecord record : network.storages().values()) {
                if (!record.dimension().equals(dimension)) {
                    continue;
                }
                addChestPositions(player.serverLevel(), record.pos(), color, unique);
                addMembershipPositions(player.serverLevel(), record.pos(), name, color, memberships);
            }
        }
        List<S2CNetworkOverlayPayload.Entry> entries = new ArrayList<>();
        for (Map.Entry<BlockPos, Integer> entry : unique.entrySet()) {
            entries.add(new S2CNetworkOverlayPayload.Entry(entry.getKey(), entry.getValue()));
        }
        return new S2CNetworkOverlayPayload(entries, new ArrayList<>(memberships.values()));
    }

    /**
     * 登録座標を所属一覧へ入れる。ダブルチェストは両側を同じネットワークにする。
     */
    private static void addMembershipPositions(
            ServerLevel level,
            BlockPos pos,
            String name,
            int color,
            Map<BlockPos, S2CNetworkOverlayPayload.Membership> memberships
    ) {
        BlockPos stored = pos.immutable();
        memberships.putIfAbsent(stored, new S2CNetworkOverlayPayload.Membership(stored, name, color));
        if (!level.hasChunkAt(pos)) {
            // 未ロードでも保存座標は所属判定に使う
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ChestBlock) || !DoubleChestNormalizer.isDoubleChest(level, pos)) {
            return;
        }
        BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state)).immutable();
        memberships.putIfAbsent(other, new S2CNetworkOverlayPayload.Membership(other, name, color));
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
        // 登録が外れた位置や、壊れたあとに置き直した箱は塗らない
        if (StorageAdapterFactory.status(level, pos) == StorageStatus.MISSING) {
            return;
        }
        unique.putIfAbsent(pos.immutable(), color);
        if (DoubleChestNormalizer.isDoubleChest(level, pos)) {
            BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state));
            unique.putIfAbsent(other.immutable(), color);
        }
    }
}
