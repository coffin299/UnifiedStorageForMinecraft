package com.coffin299.unifiedstorage.networkpacket;

/**
 * ターミナル操作種別。数量はサーバーが決める。
 */
public enum TerminalAction {
    EXTRACT_STACK,
    EXTRACT_ONE,
    EXTRACT_ALL,
    INSERT_SLOT,
    INSERT_ALL,
    SET_PAGE,
    SET_SEARCH,
    SET_SORT,
    SET_VIEW_FILTER,
    UNLINK_STORAGE,
    SET_PRIORITY,
    RENAME,
    TOGGLE_PUBLIC,
    DISCONNECT,
    OPEN_CRAFT,
    SAVE_PATTERN,
    CRAFT_PATTERN,
    DELETE_PATTERN,
    SET_STORAGE_FILTER,
    SET_INTERFACE,
    REQUEST_SYNC,
    SET_COLOR,
    SET_ROWS,
    EMI_FILL
}
