package com.coffin299.unifiedstorage.automation;

/**
 * Interface のレッドストーン制御。
 */
public enum RedstoneMode {
    ALWAYS,
    REQUIRE_SIGNAL,
    REQUIRE_NO_SIGNAL;

    public boolean allows(boolean powered) {
        return switch (this) {
            case ALWAYS -> true;
            case REQUIRE_SIGNAL -> powered;
            case REQUIRE_NO_SIGNAL -> !powered;
        };
    }

    public RedstoneMode next() {
        return switch (this) {
            case ALWAYS -> REQUIRE_SIGNAL;
            case REQUIRE_SIGNAL -> REQUIRE_NO_SIGNAL;
            case REQUIRE_NO_SIGNAL -> ALWAYS;
        };
    }
}
