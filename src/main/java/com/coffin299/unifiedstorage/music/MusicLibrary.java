package com.coffin299.unifiedstorage.music;

import com.coffin299.unifiedstorage.UnifiedStorage;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * サーバー共有の音源ライブラリ。メタデータとファイルを分離して保存する。
 */
public final class MusicLibrary {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static MusicLibrary instance;

    private final Path root;
    private final Path libraryFile;
    private final Path tracksDir;
    private final Map<UUID, MusicTrack> tracks = new LinkedHashMap<>();
    private final Map<String, UUID> checksumIndex = new LinkedHashMap<>();

    public MusicLibrary(Path root) {
        this.root = root;
        this.libraryFile = root.resolve("library.json");
        this.tracksDir = root.resolve("tracks");
    }

    public static synchronized MusicLibrary get() {
        if (instance == null) {
            instance = new MusicLibrary(MusicPaths.root());
            instance.load();
        }
        return instance;
    }

    public static synchronized void resetForTests(MusicLibrary library) {
        instance = library;
    }

    public synchronized void load() {
        this.tracks.clear();
        this.checksumIndex.clear();
        try {
            Files.createDirectories(this.tracksDir);
            Files.createDirectories(this.root.resolve("tmp"));
            if (!Files.isRegularFile(this.libraryFile)) {
                return;
            }
            try (Reader reader = Files.newBufferedReader(this.libraryFile, StandardCharsets.UTF_8)) {
                JsonObject rootJson = JsonParser.parseReader(reader).getAsJsonObject();
                JsonArray array = rootJson.getAsJsonArray("tracks");
                for (int i = 0; i < array.size(); i++) {
                    MusicTrack track = MusicTrack.fromJson(array.get(i).getAsJsonObject());
                    this.tracks.put(track.id(), track);
                    this.checksumIndex.put(track.checksum(), track.id());
                }
            }
        } catch (Exception exception) {
            UnifiedStorage.LOGGER.error("Failed to load music library", exception);
        }
    }

    public synchronized void save() {
        try {
            Files.createDirectories(this.root);
            JsonObject rootJson = new JsonObject();
            JsonArray array = new JsonArray();
            for (MusicTrack track : this.tracks.values()) {
                array.add(track.toJson());
            }
            rootJson.add("tracks", array);
            Path tmp = this.libraryFile.resolveSibling("library.json.tmp");
            try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                GSON.toJson(rootJson, writer);
            }
            Files.move(tmp, this.libraryFile, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException exception) {
            try {
                Files.writeString(this.libraryFile, GSON.toJson(toRootJson()), StandardCharsets.UTF_8);
            } catch (IOException nested) {
                UnifiedStorage.LOGGER.error("Failed to save music library", nested);
            }
        }
    }

    public synchronized Optional<MusicTrack> findByChecksum(String checksum) {
        UUID id = this.checksumIndex.get(checksum);
        return id == null ? Optional.empty() : Optional.ofNullable(this.tracks.get(id));
    }

    public synchronized Optional<MusicTrack> get(UUID id) {
        return Optional.ofNullable(this.tracks.get(id));
    }

    public synchronized Collection<MusicTrack> all() {
        return List.copyOf(this.tracks.values());
    }

    public synchronized List<MusicTrack> search(String titleQuery, String artistQuery, int page, int pageSize) {
        List<MusicTrack> matched = filtered(titleQuery, artistQuery);
        int from = Math.max(0, page) * pageSize;
        if (from >= matched.size()) {
            return List.of();
        }
        int to = Math.min(matched.size(), from + pageSize);
        return matched.subList(from, to);
    }

    public synchronized int pageCount(String titleQuery, String artistQuery, int pageSize) {
        int size = filtered(titleQuery, artistQuery).size();
        return Math.max(1, (size + pageSize - 1) / pageSize);
    }

    public synchronized int totalCount(String titleQuery, String artistQuery) {
        return filtered(titleQuery, artistQuery).size();
    }

    public synchronized boolean canAcceptNewTrack(long incomingBytes) {
        if (this.tracks.size() >= MusicConfig.MAX_TRACKS.get()) {
            return false;
        }
        return usedBytes() + incomingBytes <= MusicConfig.MAX_LIBRARY_BYTES.get();
    }

    public synchronized long usedBytes() {
        long total = 0L;
        for (MusicTrack track : this.tracks.values()) {
            total += track.fileSize();
        }
        return total;
    }

    /**
     * 表示用メタデータだけを更新する。保存ファイル名とチェックサムは変えない。
     */
    public synchronized Optional<MusicTrack> updateMetadata(UUID id, String title, String artist, String originalFileName) {
        MusicTrack current = this.tracks.get(id);
        if (current == null) {
            return Optional.empty();
        }
        MusicTrack updated = new MusicTrack(
                current.id(),
                title,
                artist,
                originalFileName,
                current.originalFormat(),
                current.durationSeconds(),
                current.fileSize(),
                current.uploaderId(),
                current.uploaderName(),
                current.uploadedAt(),
                current.storedFileName(),
                current.checksum()
        );
        this.tracks.put(id, updated);
        save();
        return Optional.of(updated);
    }

    public synchronized MusicTrack add(MusicTrack track) {
        this.tracks.put(track.id(), track);
        this.checksumIndex.put(track.checksum(), track.id());
        save();
        return track;
    }

    public synchronized Optional<MusicTrack> remove(UUID id) {
        MusicTrack removed = this.tracks.remove(id);
        if (removed == null) {
            return Optional.empty();
        }
        this.checksumIndex.remove(removed.checksum());
        try {
            Path file = this.tracksDir.resolve(removed.storedFileName()).normalize();
            if (file.startsWith(this.tracksDir.normalize())) {
                Files.deleteIfExists(file);
            }
        } catch (IOException exception) {
            UnifiedStorage.LOGGER.warn("Failed to delete track file {}", removed.storedFileName(), exception);
        }
        save();
        return Optional.of(removed);
    }

    public Path trackPath(MusicTrack track) {
        Path file = this.tracksDir.resolve(track.storedFileName()).normalize();
        if (!file.startsWith(this.tracksDir.normalize())) {
            throw new IllegalArgumentException("invalid stored file");
        }
        return file;
    }

    public Path tracksDir() {
        return this.tracksDir;
    }

    private List<MusicTrack> filtered(String titleQuery, String artistQuery) {
        String title = titleQuery == null ? "" : titleQuery.toLowerCase(Locale.ROOT);
        String artist = artistQuery == null ? "" : artistQuery.toLowerCase(Locale.ROOT);
        List<MusicTrack> matched = new ArrayList<>();
        for (MusicTrack track : this.tracks.values()) {
            boolean titleHit = title.isEmpty()
                    || track.title().toLowerCase(Locale.ROOT).contains(title)
                    || track.originalFileName().toLowerCase(Locale.ROOT).contains(title);
            if (!titleHit) {
                continue;
            }
            if (!artist.isEmpty() && !track.artist().toLowerCase(Locale.ROOT).contains(artist)) {
                continue;
            }
            matched.add(track);
        }
        return matched;
    }

    private JsonObject toRootJson() {
        JsonObject rootJson = new JsonObject();
        JsonArray array = new JsonArray();
        for (MusicTrack track : this.tracks.values()) {
            array.add(track.toJson());
        }
        rootJson.add("tracks", array);
        return rootJson;
    }
}
