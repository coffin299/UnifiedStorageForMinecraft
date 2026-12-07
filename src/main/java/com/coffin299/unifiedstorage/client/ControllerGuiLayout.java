package com.coffin299.unifiedstorage.client;

/**
 * Controller 統合 GUI の座標。縦長レイアウト。
 */
public final class ControllerGuiLayout {
    // 縦長パネル
    public static final int WIDTH = 194;
    public static final int HEIGHT = 372;
    // 仮想アイテムグリッド
    public static final int ITEM_X = 8;
    public static final int ITEM_Y = 48;
    public static final int COLS = 9;
    public static final int ROWS = 9;
    // 一覧の下に作業台を置く
    public static final int CRAFT_X = 8;
    public static final int CRAFT_Y = 226;
    public static final int RESULT_X = 78;
    public static final int RESULT_Y = 244;
    public static final int PATTERN_X = 104;
    public static final int PATTERN_Y = 226;
    public static final int PATTERN_BUTTON_Y = 262;
    // プレイヤーインベントリ
    public static final int INV_X = 16;
    public static final int INV_Y = 286;
    public static final int HOTBAR_Y = 344;
    // 倉庫タブの表示行数
    public static final int STORAGE_VISIBLE = 16;

    private ControllerGuiLayout() {
    }
}
