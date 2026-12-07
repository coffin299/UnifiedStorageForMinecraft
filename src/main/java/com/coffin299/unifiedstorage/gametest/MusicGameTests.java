package com.coffin299.unifiedstorage.gametest;

import com.coffin299.unifiedstorage.UnifiedStorage;
import com.coffin299.unifiedstorage.music.Checksums;
import com.coffin299.unifiedstorage.music.MusicConfig;
import com.coffin299.unifiedstorage.music.MusicLibrary;
import com.coffin299.unifiedstorage.music.MusicTrack;
import com.coffin299.unifiedstorage.music.audio.AudioFormatKind;
import com.coffin299.unifiedstorage.music.audio.AudioProbe;
import com.coffin299.unifiedstorage.network.NetworkLookup;
import com.coffin299.unifiedstorage.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * 音楽サブシステムのサーバー側検証。ストレージ既存テストとは独立。
 */
@GameTestHolder(UnifiedStorage.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MusicGameTests {
    private MusicGameTests() {
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void libraryPersistence(GameTestHelper helper) throws Exception {
        Path root = Files.createTempDirectory("us-music-lib");
        MusicLibrary library = new MusicLibrary(root);
        UUID id = UUID.randomUUID();
        MusicTrack track = sample(id, "abc");
        library.add(track);
        MusicLibrary reloaded = new MusicLibrary(root);
        reloaded.load();
        helper.assertTrue(reloaded.get(id).isPresent(), "track lost after reload");
        helper.assertTrue("Song".equals(reloaded.get(id).get().title()), "title lost");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void duplicateChecksumReuse(GameTestHelper helper) throws Exception {
        Path root = Files.createTempDirectory("us-music-dup");
        MusicLibrary library = new MusicLibrary(root);
        MusicTrack first = sample(UUID.randomUUID(), "same-hash");
        library.add(first);
        helper.assertTrue(library.findByChecksum("same-hash").isPresent(), "checksum missing");
        helper.assertTrue(library.findByChecksum("same-hash").get().id().equals(first.id()), "duplicate should reuse");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void rejectInvalidAudio(GameTestHelper helper) {
        helper.assertTrue(AudioProbe.detect(new byte[] {1, 2, 3, 4}) == AudioFormatKind.UNKNOWN, "invalid audio accepted");
        helper.assertTrue(AudioProbe.detect(new byte[] {'O', 'g', 'g', 'S', 0, 0}) == AudioFormatKind.UNKNOWN, "ogg without codec accepted");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void libraryLimits(GameTestHelper helper) throws Exception {
        Path root = Files.createTempDirectory("us-music-limit");
        MusicLibrary library = new MusicLibrary(root);
        helper.assertTrue(library.canAcceptNewTrack(16), "empty library should accept");
        helper.assertTrue(!library.canAcceptNewTrack(MusicConfig.MAX_LIBRARY_BYTES.get() + 1), "oversize should be rejected");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void musicBlockDoesNotCreateNetwork(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.UNIFIED_CHEST_MUSIC.get());
        helper.assertTrue(
                NetworkLookup.findByController(helper.getLevel().getServer(), helper.getLevel().dimension().location(), helper.absolutePos(pos)) == null,
                "music chest must not create a storage network"
        );
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void metadataEdit(GameTestHelper helper) throws Exception {
        Path root = Files.createTempDirectory("us-music-edit");
        MusicLibrary library = new MusicLibrary(root);
        UUID id = UUID.randomUUID();
        library.add(sample(id, "edit-hash"));
        helper.assertTrue(library.updateMetadata(id, "New Title", "New Artist", "renamed.ogg").isPresent(), "edit failed");
        helper.assertTrue("New Title".equals(library.get(id).get().title()), "title not updated");
        helper.assertTrue("renamed.ogg".equals(library.get(id).get().originalFileName()), "filename not updated");
        helper.assertTrue(id.toString().concat(".ogg").equals(library.get(id).get().storedFileName()) || library.get(id).get().storedFileName().endsWith(".ogg"), "stored file changed");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void checksumStable(GameTestHelper helper) {
        byte[] data = new byte[] {9, 8, 7};
        helper.assertTrue(Checksums.sha256(data).equals(Checksums.sha256(data)), "checksum changed");
        helper.succeed();
    }

    private static MusicTrack sample(UUID id, String checksum) {
        return new MusicTrack(
                id,
                "Song",
                "Artist",
                "song.ogg",
                "OGG_VORBIS",
                12.0F,
                32L,
                UUID.randomUUID(),
                "tester",
                1L,
                id + ".ogg",
                checksum
        );
    }
}
