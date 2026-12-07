package com.coffin299.unifiedstorage.client;

/**
 * Controller 統合 GUI の座標。一覧の段数で高さを変える。
 */
public final class ControllerGuiLayout {
    // 横幅
    public static final int WIDTH = 220;
    // 仮想アイテムグリッド
    public static final int ITEM_X = 8;
    public static final int ITEM_Y = 46;
    public static final int COLS = 9;
    public static final int MIN_ROWS = 2;
    public static final int MAX_ROWS = 9;
    // 一覧の下に作業台を置く
    public static final int CRAFT_X = 8;
    public static final int RESULT_X = 78;
    public static final int PATTERN_X = 118;
    // プレイヤーインベントリ
    public static final int INV_X = 29;
    // 倉庫タブの最大表示行数
    public static final int STORAGE_VISIBLE = 16;
    // いま表示している一覧の段数
    private static int rows = 6;
    // ホットバーが画面内に残るか判定する画面高さ
    private static int screenHeight = 240;

    private ControllerGuiLayout() {
    }

    public static int rows() {
        return rows;
    }

    public static void setRows(int value) {
        // 段数は最小と最大の間に収める
        rows = Math.max(MIN_ROWS, Math.min(MAX_ROWS, value));
    }

    public static void setScreenHeight(int height) {
        // 開いている画面の高さを覚えて、収まる段数を決める
        screenHeight = Math.max(120, height);
    }

    public static int craftY() {
        // 件数行の下から作業台を始める
        return countsY() + 12;
    }

    public static int resultY() {
        return craftY() + 18;
    }

    public static int patternY() {
        return craftY();
    }

    public static int patternButtonY() {
        // 3x3 作業台の下へ置き、インベントリ枠と重ねない
        return craftY() + 58;
    }

    public static int countsY() {
        return ITEM_Y + rows * 18 + 2;
    }

    public static int storageVisible() {
        int visible = STORAGE_VISIBLE;
        // 倉庫一覧が長くてもホットバー枠が画面内に残る行数まで減らす
        while (visible > 4 && storageHeight(visible) > screenHeight) {
            visible--;
        }
        return visible;
    }

    public static int invY() {
        int tab = ClientTerminalState.tab();
        if (tab == 1) {
            // 倉庫一覧の下
            return ITEM_Y + storageVisible() * 10 + 8;
        }
        if (tab == 2) {
            // 名前・色の操作欄の下
            return 232;
        }
        // 保存ボタンの下に余白を空けてインベントリを始める
        return patternButtonY() + 24;
    }

    public static int hotbarY() {
        return invY() + 58;
    }

    public static int height() {
        // ホットバー枠の下に余白を足す
        return hotbarY() + 20;
    }

    /**
     * 画面にホットバー枠まで収まる最大段数。
     */
    public static int maxRowsFor(int height) {
        int previousRows = rows;
        int fit = MIN_ROWS;
        for (int candidate = MIN_ROWS; candidate <= MAX_ROWS; candidate++) {
            rows = candidate;
            if (itemsHeight() <= height) {
                fit = candidate;
            }
        }
        rows = previousRows;
        return fit;
    }

    private static int itemsHeight() {
        // 一覧タブの高さだけを段数候補の判定に使う
        int craft = countsY() + 12;
        // 作業台 54px、保存ボタン、インベントリ開始までの余白
        int inventory = craft + 58 + 24;
        return inventory + 58 + 20;
    }

    private static int storageHeight(int visible) {
        int inventory = ITEM_Y + visible * 10 + 8;
        return inventory + 58 + 20;
    }
}
