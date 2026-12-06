package com.coffin299.unifiedstorage.automation;

/**
 * Interface の搬入出モード。
 */
public enum InterfaceMode {
    IMPORT,
    EXPORT,
    BOTH;

    public InterfaceMode next() {
        return switch (this) {
            case IMPORT -> EXPORT;
            case EXPORT -> BOTH;
            case BOTH -> IMPORT;
        };
    }
}
