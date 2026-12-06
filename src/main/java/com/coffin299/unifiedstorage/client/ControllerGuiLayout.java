package com.coffin299.unifiedstorage.client;

/**
 * Controller 統合 GUI の座標。Menu と Screen で共有する。
 */
public final class ControllerGuiLayout {
    // 大きめパネル
    public static final int WIDTH = 276;
    public static final int HEIGHT = 256;
    // 仮想アイテムグリッド
    public static final int ITEM_X = 8;
    public static final int ITEM_Y = 42;
    public static final int COLS = 9;
    public static final int ROWS = 6;
    // 右側クラフト
    public static final int CRAFT_X = 184;
    public static final int CRAFT_Y = 42;
    public static final int RESULT_X = 238;
    public static final int RESULT_Y = 60;
    // プレイヤーインベントリを中央寄せ
    public static final int INV_X = 57;
    public static final int INV_Y = 174;
    public static final int HOTBAR_Y = 232;

    private ControllerGuiLayout() {
    }
}
