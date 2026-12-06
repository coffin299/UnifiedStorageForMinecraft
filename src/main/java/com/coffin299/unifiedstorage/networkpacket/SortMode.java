package com.coffin299.unifiedstorage.networkpacket;

/**
 * 表示ソート。
 */
public enum SortMode {
    NAME_ASC,
    NAME_DESC,
    COUNT_ASC,
    COUNT_DESC,
    MOD_ID;

    public SortMode next() {
        return switch (this) {
            case NAME_ASC -> NAME_DESC;
            case NAME_DESC -> COUNT_ASC;
            case COUNT_ASC -> COUNT_DESC;
            case COUNT_DESC -> MOD_ID;
            case MOD_ID -> NAME_ASC;
        };
    }
}
