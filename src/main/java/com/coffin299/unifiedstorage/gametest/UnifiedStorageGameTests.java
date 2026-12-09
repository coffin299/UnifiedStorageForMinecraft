package com.coffin299.unifiedstorage.gametest;

import com.coffin299.unifiedstorage.UnifiedStorage;
import com.coffin299.unifiedstorage.crafting.CraftingService;
import com.coffin299.unifiedstorage.data.NetworkSavedData;
import com.coffin299.unifiedstorage.filter.StorageFilter;
import com.coffin299.unifiedstorage.network.NetworkGraph;
import com.coffin299.unifiedstorage.network.NetworkLookup;
import com.coffin299.unifiedstorage.network.NetworkRuntime;
import com.coffin299.unifiedstorage.network.StorageNetwork;
import com.coffin299.unifiedstorage.network.StorageRecord;
import com.coffin299.unifiedstorage.registry.ModBlocks;
import com.coffin299.unifiedstorage.storage.DoubleChestNormalizer;
import com.coffin299.unifiedstorage.storage.ItemStackKey;
import com.coffin299.unifiedstorage.storage.StorageAdapter;
import com.coffin299.unifiedstorage.storage.StorageAdapterFactory;
import com.coffin299.unifiedstorage.storage.StorageLinkService;
import com.coffin299.unifiedstorage.storage.StorageNameService;
import com.coffin299.unifiedstorage.storage.StorageStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

/**
 * 仕様 16 のサーバー側検証。
 */
@GameTestHolder(UnifiedStorage.MOD_ID)
@PrefixGameTestTemplate(false)
public final class UnifiedStorageGameTests {
    private UnifiedStorageGameTests() {
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void networkCreation(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.STORAGE_CONTROLLER.get());
        StorageNetwork network = NetworkLookup.findByController(helper.getLevel().getServer(), helper.getLevel().dimension().location(), helper.absolutePos(pos));
        helper.assertTrue(network != null, "network missing");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void registerAndAggregate(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos controller = new BlockPos(1, 1, 1);
        BlockPos chestA = new BlockPos(2, 1, 1);
        BlockPos chestB = new BlockPos(3, 1, 1);
        helper.setBlock(controller, ModBlocks.STORAGE_CONTROLLER.get());
        helper.setBlock(chestA, Blocks.CHEST);
        helper.setBlock(chestB, Blocks.CHEST);
        ChestBlockEntity a = (ChestBlockEntity) helper.getBlockEntity(chestA);
        ChestBlockEntity b = (ChestBlockEntity) helper.getBlockEntity(chestB);
        a.setItem(0, new ItemStack(Items.DIAMOND, 64));
        b.setItem(0, new ItemStack(Items.DIAMOND, 64));
        StorageNetwork network = NetworkLookup.findByController(level.getServer(), level.dimension().location(), helper.absolutePos(controller));
        network.storages().put(key(level, helper.absolutePos(chestA)), record(level, helper.absolutePos(chestA)));
        network.storages().put(key(level, helper.absolutePos(chestB)), record(level, helper.absolutePos(chestB)));
        NetworkSavedData.get(level.getServer()).markDirty();
        var snapshot = NetworkRuntime.cache().getOrRebuild(level.getServer(), network.id(), true);
        long diamonds = snapshot.entries.stream()
                .filter(e -> e.key().matches(new ItemStack(Items.DIAMOND)))
                .mapToLong(e -> e.count())
                .sum();
        helper.assertTrue(diamonds == 128, "expected 128 diamonds, got " + diamonds);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void insertExtractNoDup(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos controller = new BlockPos(1, 1, 1);
        BlockPos chest = new BlockPos(2, 1, 1);
        helper.setBlock(controller, ModBlocks.STORAGE_CONTROLLER.get());
        helper.setBlock(chest, Blocks.CHEST);
        StorageNetwork network = NetworkLookup.findByController(level.getServer(), level.dimension().location(), helper.absolutePos(controller));
        network.storages().put(key(level, helper.absolutePos(chest)), record(level, helper.absolutePos(chest)));
        ItemStack leftover = NetworkRuntime.transfer().insert(level.getServer(), network.id(), new ItemStack(Items.IRON_INGOT, 16));
        helper.assertTrue(leftover.isEmpty(), "insert leftover");
        ItemStack extracted = NetworkRuntime.transfer().extract(level.getServer(), network.id(), ItemStackKey.of(new ItemStack(Items.IRON_INGOT)), 16);
        helper.assertTrue(extracted.getCount() == 16, "extract count");
        ChestBlockEntity chestBe = (ChestBlockEntity) helper.getBlockEntity(chest);
        helper.assertTrue(chestBe.getItem(0).isEmpty(), "chest should be empty");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void componentsAreDistinct(GameTestHelper helper) {
        ItemStack plain = new ItemStack(Items.DIAMOND_SWORD);
        ItemStack named = new ItemStack(Items.DIAMOND_SWORD);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Named"));
        helper.assertTrue(!ItemStackKey.of(plain).equals(ItemStackKey.of(named)), "components must differ");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void doubleChestNotDoubleCounted(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos left = new BlockPos(1, 1, 1);
        BlockPos right = new BlockPos(2, 1, 1);
        helper.setBlock(left, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.LEFT));
        helper.setBlock(right, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.RIGHT));
        BlockPos canonicalLeft = DoubleChestNormalizer.canonicalPos(level, helper.absolutePos(left));
        BlockPos canonicalRight = DoubleChestNormalizer.canonicalPos(level, helper.absolutePos(right));
        helper.assertTrue(canonicalLeft.equals(canonicalRight), "double chest canonical mismatch");
        StorageAdapter adapter = StorageAdapterFactory.create(level, canonicalLeft, null);
        helper.assertTrue(adapter != null && adapter.getSlots() == 54, "combined slots");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void filterAndPriority(GameTestHelper helper) {
        StorageFilter filter = new StorageFilter();
        filter.denyItems().add(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(Items.DIRT));
        filter.allowItems().add(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(Items.DIRT));
        helper.assertTrue(!filter.allowsInsert(new ItemStack(Items.DIRT), 0), "deny must win");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void cycleDetection(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        NetworkSavedData data = NetworkSavedData.get(level.getServer());
        StorageNetwork a = new StorageNetwork(UUID.randomUUID(), level.dimension().location(), new BlockPos(0, 64, 0), UUID.randomUUID());
        StorageNetwork b = new StorageNetwork(UUID.randomUUID(), level.dimension().location(), new BlockPos(1, 64, 0), UUID.randomUUID());
        StorageNetwork c = new StorageNetwork(UUID.randomUUID(), level.dimension().location(), new BlockPos(2, 64, 0), UUID.randomUUID());
        data.put(a);
        data.put(b);
        data.put(c);
        helper.assertTrue(NetworkGraph.connect(data, a.id(), b.id()), "a-b");
        helper.assertTrue(NetworkGraph.connect(data, b.id(), c.id()), "b-c");
        helper.assertTrue(!NetworkGraph.connect(data, c.id(), a.id()), "cycle must fail");
        data.remove(a.id());
        data.remove(b.id());
        data.remove(c.id());
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void unloadedChunkSafe(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos far = new BlockPos(3_000_000, 64, 3_000_000);
        helper.assertTrue(!level.hasChunkAt(far), "far chunk unexpectedly loaded");
        helper.assertTrue(StorageAdapterFactory.status(level, far) == StorageStatus.UNLOADED, "must be unloaded");
        helper.assertTrue(StorageAdapterFactory.create(level, far, null) == null, "must not load");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void craftFromNetwork(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos controller = new BlockPos(1, 1, 1);
        BlockPos chest = new BlockPos(2, 1, 1);
        helper.setBlock(controller, ModBlocks.STORAGE_CONTROLLER.get());
        helper.setBlock(chest, Blocks.CHEST);
        ChestBlockEntity chestBe = (ChestBlockEntity) helper.getBlockEntity(chest);
        chestBe.setItem(0, new ItemStack(Items.OAK_PLANKS, 4));
        StorageNetwork network = NetworkLookup.findByController(level.getServer(), level.dimension().location(), helper.absolutePos(controller));
        network.storages().put(key(level, helper.absolutePos(chest)), record(level, helper.absolutePos(chest)));
        CraftingInput input = CraftingInput.of(2, 2, List.of(
                new ItemStack(Items.OAK_PLANKS),
                new ItemStack(Items.OAK_PLANKS),
                new ItemStack(Items.OAK_PLANKS),
                new ItemStack(Items.OAK_PLANKS)
        ));
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        ItemStack result = CraftingService.craftOnce(level, network, input, player);
        helper.assertTrue(!result.isEmpty() && result.is(Items.CRAFTING_TABLE), "crafting table expected");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void permissionCheck(GameTestHelper helper) {
        StorageNetwork network = new StorageNetwork(UUID.randomUUID(), helper.getLevel().dimension().location(), BlockPos.ZERO, UUID.randomUUID());
        helper.assertTrue(!network.canAccess(UUID.randomUUID()), "stranger denied");
        network.setPubliclyAccessible(true);
        helper.assertTrue(network.canAccess(UUID.randomUUID()), "public allowed");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void persistenceRoundTrip(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        NetworkSavedData data = NetworkSavedData.get(level.getServer());
        StorageNetwork network = new StorageNetwork(UUID.randomUUID(), level.dimension().location(), new BlockPos(4, 70, 4), UUID.randomUUID());
        network.setName("Persist");
        data.put(network);
        var tag = data.save(new net.minecraft.nbt.CompoundTag(), level.registryAccess());
        NetworkSavedData loaded = NetworkSavedData.load(tag, level.registryAccess());
        helper.assertTrue(loaded.get(network.id()) != null, "reload failed");
        helper.assertTrue("Persist".equals(loaded.get(network.id()).name()), "name lost");
        helper.assertTrue(loaded.get(network.id()).color() == network.color(), "color lost");
        helper.assertTrue(network.color() != 0, "color missing");
        data.remove(network.id());
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void linkedChestUsesNetworkName(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos controller = new BlockPos(1, 1, 1);
        BlockPos chestPos = new BlockPos(2, 1, 1);
        helper.setBlock(controller, ModBlocks.STORAGE_CONTROLLER.get());
        helper.setBlock(chestPos, Blocks.CHEST);
        ChestBlockEntity chest = (ChestBlockEntity) helper.getBlockEntity(chestPos);
        // 登録前の名前を残してから、ネットワーク名へ付け替える
        StorageNameService.setDisplayName(chest, "Old Chest");
        // 名前変更で中身が消えないことを見る
        chest.setItem(0, new ItemStack(Items.DIAMOND, 12));
        StorageNetwork network = NetworkLookup.findByController(
                level.getServer(),
                level.dimension().location(),
                helper.absolutePos(controller)
        );
        network.setName("Warehouse");
        StorageRecord record = record(level, helper.absolutePos(chestPos));
        network.storages().put(record.identityKey(), record);
        StorageNameService.apply(level, network, record);
        helper.assertTrue(chest.getCustomName() != null, "name missing");
        helper.assertTrue("Warehouse".equals(chest.getCustomName().getString()), "network name not applied");
        helper.assertTrue(chest.getItem(0).is(Items.DIAMOND) && chest.getItem(0).getCount() == 12, "contents lost on rename");
        network.setName("Depot");
        StorageNameService.applyNetwork(level.getServer(), network);
        helper.assertTrue("Depot".equals(chest.getCustomName().getString()), "rename not applied");
        StorageNameService.restore(level.getServer(), network, record);
        helper.assertTrue(chest.getCustomName() != null, "original name missing");
        helper.assertTrue("Old Chest".equals(chest.getCustomName().getString()), "original name not restored");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void chunkNameSyncUsesStableSnapshots(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos controllerA = new BlockPos(1, 1, 1);
        BlockPos controllerB = new BlockPos(5, 1, 1);
        BlockPos chestA = new BlockPos(2, 1, 1);
        BlockPos chestB = new BlockPos(6, 1, 1);
        helper.setBlock(controllerA, ModBlocks.STORAGE_CONTROLLER.get());
        helper.setBlock(controllerB, ModBlocks.STORAGE_CONTROLLER.get());
        helper.setBlock(chestA, Blocks.CHEST);
        helper.setBlock(chestB, Blocks.CHEST);
        StorageNetwork networkA = NetworkLookup.findByController(level.getServer(), level.dimension().location(), helper.absolutePos(controllerA));
        StorageNetwork networkB = NetworkLookup.findByController(level.getServer(), level.dimension().location(), helper.absolutePos(controllerB));
        networkA.setName("Alpha");
        networkB.setName("Beta");
        StorageRecord recordA = record(level, helper.absolutePos(chestA));
        StorageRecord recordB = record(level, helper.absolutePos(chestB));
        networkA.storages().put(recordA.identityKey(), recordA);
        networkB.storages().put(recordB.identityKey(), recordB);

        // 同じチャンクの名前適用を連続実行し、ネットワークが複数でも走査が安定することを確認
        var loadedNetworks = NetworkSavedData.get(level.getServer()).all();
        NetworkSavedData.get(level.getServer()).remove(networkB.id());
        helper.assertTrue(loadedNetworks.contains(networkB), "all() must return a stable snapshot");
        NetworkSavedData.get(level.getServer()).put(networkB);
        var chunkPos = new net.minecraft.world.level.ChunkPos(helper.absolutePos(chestA));
        for (int i = 0; i < 5; i++) {
            StorageNameService.applyChunk(level, chunkPos);
        }
        // チャンク名同期の合間に登録解除・再登録しても次の走査が安定する
        helper.assertTrue(StorageLinkService.unlinkKey(level, networkA, recordA.identityKey()), "unlink during repeated sync failed");
        networkA.storages().put(recordA.identityKey(), recordA);
        StorageNameService.applyChunk(level, chunkPos);
        helper.assertTrue("Alpha".equals(((ChestBlockEntity) helper.getBlockEntity(chestA)).getCustomName().getString()), "first network name missing");
        helper.assertTrue("Beta".equals(((ChestBlockEntity) helper.getBlockEntity(chestB)).getCustomName().getString()), "second network name missing");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void brokenChestDropsLink(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos controller = new BlockPos(1, 1, 1);
        BlockPos chestPos = new BlockPos(2, 1, 1);
        helper.setBlock(controller, ModBlocks.STORAGE_CONTROLLER.get());
        helper.setBlock(chestPos, Blocks.CHEST);
        StorageNetwork network = NetworkLookup.findByController(
                level.getServer(),
                level.dimension().location(),
                helper.absolutePos(controller)
        );
        StorageRecord record = record(level, helper.absolutePos(chestPos));
        network.storages().put(record.identityKey(), record);
        // 壊す直前の状態で登録を外す
        StorageLinkService.onImminentBreak(level, helper.absolutePos(chestPos));
        helper.assertTrue(network.storages().get(record.identityKey()) == null, "broken chest stayed linked");
        // 同じ位置へ置き直しても、新しいチェストは未登録のまま
        helper.setBlock(chestPos, Blocks.AIR);
        helper.setBlock(chestPos, Blocks.CHEST);
        helper.assertTrue(network.storages().isEmpty(), "replaced chest inherited link");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void unlinkRemovesCoveringRecords(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos controller = new BlockPos(1, 1, 1);
        BlockPos left = new BlockPos(2, 1, 1);
        BlockPos right = new BlockPos(3, 1, 1);
        helper.setBlock(controller, ModBlocks.STORAGE_CONTROLLER.get());
        helper.setBlock(left, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.NORTH)
                .setValue(ChestBlock.TYPE, ChestType.LEFT));
        helper.setBlock(right, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.NORTH)
                .setValue(ChestBlock.TYPE, ChestType.RIGHT));
        StorageNetwork network = NetworkLookup.findByController(
                level.getServer(),
                level.dimension().location(),
                helper.absolutePos(controller)
        );
        // 左右が別登録のまま残っていても、片方の解除で両方外す
        StorageRecord leftRecord = record(level, helper.absolutePos(left));
        StorageRecord rightRecord = record(level, helper.absolutePos(right));
        network.storages().put(leftRecord.identityKey(), leftRecord);
        network.storages().put(rightRecord.identityKey(), rightRecord);
        boolean removed = StorageLinkService.unlinkCovering(
                level,
                network,
                network.owner(),
                helper.absolutePos(right)
        );
        helper.assertTrue(removed, "unlink missed covering records");
        helper.assertTrue(network.storages().isEmpty(), "unlink left overlay records");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void breakingDoubleChestKeepsRemainingSideLinked(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos controller = new BlockPos(1, 1, 1);
        BlockPos left = new BlockPos(2, 1, 1);
        BlockPos right = new BlockPos(3, 1, 1);
        helper.setBlock(controller, ModBlocks.STORAGE_CONTROLLER.get());
        helper.setBlock(left, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.NORTH)
                .setValue(ChestBlock.TYPE, ChestType.LEFT));
        helper.setBlock(right, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.NORTH)
                .setValue(ChestBlock.TYPE, ChestType.RIGHT));
        StorageNetwork network = NetworkLookup.findByController(level.getServer(), level.dimension().location(), helper.absolutePos(controller));
        StorageRecord record = record(level, helper.absolutePos(left));
        network.storages().put(record.identityKey(), record);
        StorageLinkService.onImminentBreak(level, helper.absolutePos(left));
        helper.setBlock(left, Blocks.AIR);
        helper.assertTrue(network.storages().size() == 1, "remaining half should stay registered");
        StorageRecord moved = network.storages().values().iterator().next();
        helper.assertTrue(moved.pos().equals(helper.absolutePos(right)), "link should move to remaining half");
        helper.succeed();
    }

    private static StorageRecord record(ServerLevel level, BlockPos pos) {
        return new StorageRecord(level.dimension().location(), pos, null, 0, new StorageFilter());
    }

    private static String key(ServerLevel level, BlockPos pos) {
        return level.dimension().location() + "@" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }
}
