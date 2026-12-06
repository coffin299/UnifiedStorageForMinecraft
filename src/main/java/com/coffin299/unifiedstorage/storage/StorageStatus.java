package com.coffin299.unifiedstorage.storage;

/**
 * 登録ストレージの実行時状態。
 */
public enum StorageStatus {
    // チャンク未ロード。強制ロードしない
    UNLOADED,
    // ブロックまたは Capability が消えている
    MISSING,
    // 操作可能
    LOADED
}
