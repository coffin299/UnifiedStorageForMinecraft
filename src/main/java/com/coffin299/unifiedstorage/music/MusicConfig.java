package com.coffin299.unifiedstorage.music;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * 音楽サブシステムの SERVER 設定。
 */
public final class MusicConfig {
    public static final ModConfigSpec SPEC;
    // 音楽機能の有効・無効
    public static final ModConfigSpec.BooleanValue ENABLED;
    // 最大アップロードサイズ（バイト）
    public static final ModConfigSpec.IntValue MAX_UPLOAD_BYTES;
    // 同時アップロード上限
    public static final ModConfigSpec.IntValue MAX_CONCURRENT_UPLOADS;
    // 共有ライブラリの最大登録数
    public static final ModConfigSpec.IntValue MAX_TRACKS;
    // 共有ライブラリの総容量上限（バイト）
    public static final ModConfigSpec.LongValue MAX_LIBRARY_BYTES;
    // バニラジュークボックス準拠の再生カットオフ距離
    public static final ModConfigSpec.IntValue PLAYBACK_RANGE;
    // 管理者限定アップロード
    public static final ModConfigSpec.BooleanValue ADMIN_ONLY_UPLOAD;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("music");
        ENABLED = builder
                .comment("Unified Chest Music を有効にする")
                .define("enabled", true);
        MAX_UPLOAD_BYTES = builder
                .comment("1ファイルあたりの最大アップロードサイズ（バイト）。初期値 50MB")
                .defineInRange("maxUploadBytes", 50 * 1024 * 1024, 1024, 200 * 1024 * 1024);
        MAX_CONCURRENT_UPLOADS = builder
                .comment("サーバー全体の同時アップロード数")
                .defineInRange("maxConcurrentUploads", 2, 1, 16);
        MAX_TRACKS = builder
                .comment("共有ライブラリの最大登録数")
                .defineInRange("maxTracks", 256, 1, 4096);
        MAX_LIBRARY_BYTES = builder
                .comment("共有ライブラリの総容量上限（バイト）。初期値 2GB")
                .defineInRange("maxLibraryBytes", 2L * 1024L * 1024L * 1024L, 1024L * 1024L, 64L * 1024L * 1024L * 1024L);
        PLAYBACK_RANGE = builder
                .comment("音声再生のカットオフ距離。バニラレコード準拠の初期値は 64")
                .defineInRange("playbackRange", 64, 8, 64);
        ADMIN_ONLY_UPLOAD = builder
                .comment("true ならオペレーターのみアップロードできる")
                .define("adminOnlyUpload", false);
        builder.pop();
        SPEC = builder.build();
    }

    private MusicConfig() {
    }

    /**
     * 設定未ロード時も既存ストレージ処理を止めない。
     */
    public static boolean enabled() {
        return SPEC.isLoaded() && ENABLED.get();
    }
}
