# Unified Storage

Minecraft 1.21.1 / NeoForge 向けのストレージ統合 Mod です。チェストや樽などの実インベントリをネットワークに登録し、Storage Controller の統合 GUI から仮想インベントリとして操作します。アイテムの実体は常に元のストレージに残ります。

## Requirements

- Minecraft 1.21.1
- NeoForge 21.1.x
- Java 21
- EMI は任意。入っていれば Controller / Storage Terminal / Crafting Terminal を作業台として認識し、レシピの + で 3x3 へ材料を置ける

## Install

1. NeoForge 1.21.1 を導入する
2. [Releases](../../releases) から `unifiedstorage-*.jar` を取得する
3. `.minecraft/mods` またはサーバーの `mods` に置く。専用サーバーでもクライアントと同じ jar を入れる

## Local build

Windows:

```bat
build.bat
runGameTest.bat
runClient.bat
```

直接実行する場合:

```bat
gradlew.bat build
gradlew.bat runGameTestServer
```

成果物は `build/libs` に出力されます。

## GitHub Release

`.github/workflows/release.yml` がビルドした jar を Release に添付します。

- Actions の **Release** で **Run workflow** を押し、タグ名（例: `v1.0.0`）を指定する
- タグを push しても同じ Release が走る

手動実行時は指定タグが作成され、そのタグに Release が作られます。

## How to use

1. Storage Controller を設置する
2. Storage Linker で Controller を右クリックしてネットワークを選択する。別の Controller を右クリックすると選択先を切り替える
3. Linker を持ったままチェスト等を右クリックして登録する。このときチェスト GUI は開かない。名前を持てるストレージはネットワーク名になり、中身はそのまま残る
4. Shift + 右クリックで登録解除する。ネットワーク名のままなら、登録前の名前へ戻る。ダブルチェストは左右まとめて外し、色も消える。登録したチェストを壊すと登録も外れ、同じ位置へ置き直しても色は付かない。ダブルチェストの片方だけ壊した場合は、残った側の登録を維持する
5. 選択後、別の Controller を Shift + 右クリックすると同一ディメンション内でネットワークを接続する。もう一度 Shift + 右クリックすると切断する
6. Controller を右クリックすると統合 GUI が開く。ホッパーは Controller へ搬入できる

Unified Chest Music を右クリックすると音楽 GUI が開く。PC 内の MP3 / OGG / OPUS をアップロードするとサーバー共有ライブラリへ登録され、Network Music Disc を生成できる。ライブラリで音源を選ぶと、曲名・アーティスト名・表示用ファイル名を編集して保存できる。音源の削除は OP（権限レベル 2）だけができる。生成した Network Music Disc の表示名は曲名になる。レコードはバニラのジュークボックスへ入れると再生する。Sophisticated Backpacks のジュークボックスアップグレードでも同じディスクを再生できる。再生処理はサーバー側で行い、PCM を近くのプレイヤーへ中継する。到達距離と減衰はバニラレコードと同じ（最大 64 ブロック、線形減衰）。バックパック再生でも同じ距離減衰を使う。専用サーバーではクライアントだけでなくサーバーの `mods` も更新する。

音源は `config/unifiedstorage/music/` に保存する。FFmpeg が PATH にあれば再生用 OGG へ変換する。変換はサーバー tick とは別スレッドで行い、完了時にチャットへ通知する。無い場合は Java デコードで再生し、GUI とログにその旨を出す。OGG 用 JOrbis はパッケージを付け替えて Mod jar に同梱する。専用サーバーでも同じ jar でデコードできる。MP3 / OPUS 用ライブラリも Mod jar に同梱する。

サーバー設定 (`config` の SERVER):

- `music.enabled` 音楽機能の有効・無効（無効でもストレージ機能は動作する）
- `music.maxUploadBytes` 最大アップロードサイズ（初期 50MB）
- `music.maxConcurrentUploads` 同時アップロード数
- `music.maxTracks` 最大登録数
- `music.maxLibraryBytes` ライブラリ総容量
- `music.playbackRange` 再生カットオフ（8〜64、初期 64）
- `music.adminOnlyUpload` 管理者限定アップロード

Storage Linker のアイテム詳細にも同じ操作手順を表示します。

Linker を持ってブロックを見ると、所属ネットワーク名を表示します。未所属なら `NONE` です。

Controller GUI 操作:

- 左クリック: 1スタック抽出
- 右クリック: 1個抽出
- Shift + 左クリック: 1スタック（最大 64 個）まで抽出
- 抽出したアイテムはホットバーではなくメインインベントリへ入る
- 一覧の下に 3x3 作業台と結果枠がある。EMI があるときは Controller GUI を開いた状態で作業台として認識され、+ でプレイヤー所持品と作業台の材料を置ける
- 作業台の下にプレイヤーインベントリの枠を表示する
- GUI が画面より高いときは、インベントリ枠が画面内に残る位置へ寄せる
- プレイヤーインベントリの Shift クリック: 収納。入りきらない分は手元に残る
- 検索欄は日本語名・英語名・アイテム ID で絞り込める
- 一覧の上でホイール: スクロール
- 件数の右の + / - で一覧の段数を 2〜9 で変える。ホットバー枠が画面内に残る段数まで増やせる
- 一覧右のスクロールバーと右余白をクリックまたはドラッグして移動できる
- ストレージ GUI と音楽 GUI の入力欄では、E キーで GUI を閉じずに文字を入力できる
- アイテム説明は GUI と JEI より手前に表示する

未ロードチャンクのストレージは未ロード表示になり、強制ロードしません。

各ネットワークには識別色が割り当てられます。GUI 上端の **ネットワーク** を押し、名前と色を変えられます。色は見本をクリックするか、`#RRGGBB` や `#RGB` を入力して保存できます。別のプレイヤー所有ネットワークと同じ名前にはできません。同じオーナーのネットワークを同じ名前にすると、同一ネットワークとして倉庫・パターン・公開設定・色を共有します。変更できるのはオーナーです。名前を変えると、登録済みで名前を持てるストレージの表示名も同じ名前になります。登録したチェストには、その色を元テクスチャへ薄く乗算表示します。ダブルチェストは左右を1つの箱として繋げて表示します。チェストを壊すと登録が外れ、同じ位置へ置き直したチェストには色が付きません。

## Architecture

- `network` / `data`: UUID ネットワークと SavedData
- `storage`: Adapter、仮想集計、収納抽出
- `filter`: 許可/拒否/タグ/Mod/数量
- `automation`: Interface、ホッパー、レッドストーン
- `crafting`: RecipeManager とパターン
- `menu` / `client` / `networkpacket`: GUI と通信
- `compat.emi`: EMI 任意連携。作業台登録とレシピ流し込み
- `music`: Unified Chest Music。ストレージネットワークとは独立したサブシステム

## Implemented features

- Storage Controller と Storage Linker に操作を集約
- Controller の少し横長な統合 GUI（一覧、倉庫、ネットワーク、3x3 作業台と結果枠）。背景は半透明の最小描画
- 旧 Terminal / Interface / Crafting Terminal / Network Bridge は既存ワールド互換のため登録を維持
- IItemHandler と Container フォールバック
- ダブルチェストの二重集計防止
- 仮想スロット、検索、ソート、表示フィルター
- 一覧の段数を + / - で変更し、ホットバー枠を画面内に残す
- 優先度とストレージフィルター
- ネットワーク統計
- Interface の搬入出、ホッパー互換、レッドストーン 3 モード
- 3x3 クラフト、材料補充、保存済みパターンの実行、単一レシピ自動クラフト
- 権限、未ロード対応、ワールド永続化
- ネットワーク名の変更（重複不可）と識別色の変更（見本または `#RRGGBB`）
- 登録チェストへの薄い乗算オーバーレイ
- Linker 所持中の照準で所属ネットワーク名を表示（未所属は NONE）
- Unified Chest Music による音源アップロード、共有ライブラリ、Network Music Disc、バニラジュークボックス再生、Sophisticated Backpacks ジュークボックス再生
- 英語/日本語翻訳、Creative Tab

## Known limits

- ネットワーク間接続は同一ディメンションのみ
- 複数段階クラフトは `CraftingPlanner` で拡張可能な構造とし、実行の確実な対象は単一レシピ
- GUI はコード描画の半透明パネルを使う
- 音楽機能は共有ライブラリ方式。クライアントは外部音源を直接再生しない
- Sophisticated Backpacks 連携は任意。未導入でもバニラジュークボックス再生は動く
- FFmpeg は任意。未導入でも Java デコードで動作する
- OGG 再生はパッケージ付け替え済み JOrbis を Mod jar に同梱する。専用サーバーでも単体でデコードできる
