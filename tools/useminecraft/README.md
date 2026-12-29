# UseMinecraft

Minecraft Java Edition の画面を操作する検証用のクライアント MOD。Minecraft の入力ハンドラーで操作し、ゲームの描画結果を PNG で取得する。操作指示は Java CLI と MOD の間で、ゲームディレクトリ内のファイルを通してやりとりする。

## 起動

JDK 21、Minecraft 1.21.1、NeoForge 21.1.244 を使用する。リポジトリルートから独立した Gradle プロジェクトをビルドする。

```sh
sh gradlew -p tools/useminecraft build
```

`tools/useminecraft/build/libs/useminecraft-0.1.0.jar` を検証クライアントの `mods` に入れ、JVM 引数 `-Duseminecraft.enabled=true` を指定して起動する。開発用の単体クライアントは `sh gradlew -p tools/useminecraft runClient` で起動できる。テスト対象の MOD とゲームワールドはクライアント側で用意する。

## 操作

`GAME_DIR` に対象クライアントのゲームディレクトリを指定する。出力される PNG のピクセルを基準にクリックとホバーの座標を指定する。`inspect` の `widgets` は標準的なウィジェットのテキストと GUI 内の座標を返す。ピクセル座標に直すときは、横方向に `width / guiWidth`、縦方向に `height / guiHeight` を掛ける。独自描画のタブやゲージは PNG で位置を確認する。

```sh
java tools/useminecraft/UseMinecraft.java GAME_DIR inspect
java tools/useminecraft/UseMinecraft.java GAME_DIR use
java tools/useminecraft/UseMinecraft.java GAME_DIR wait-screen GuiAMEElectricMachine
java tools/useminecraft/UseMinecraft.java GAME_DIR screenshot machine.png
java tools/useminecraft/UseMinecraft.java GAME_DIR hover 434 374
java tools/useminecraft/UseMinecraft.java GAME_DIR click 434 374 left shift
java tools/useminecraft/UseMinecraft.java GAME_DIR key Escape
java tools/useminecraft/UseMinecraft.java GAME_DIR type sandstone
```

- `use` はワールド内で照準を合わせた対象に右クリックする。`click` と `hover` は開いている画面を操作し、`type` はフォーカス中の入力欄に文字を送る。
- `wait-screen` は画面クラス名の部分一致を待つ。`key` はキーを押して離す。`screenshot` は PNG の絶対パスを返す。
- 起動するたびに `GAME_DIR/useminecraft/` に新しいセッションを作る。画面とスクリーンショットには Minecraft の通常の描画環境を使う。操作とキャプチャの実装はゲーム内で動く。

## 実機検証の例

[Astral Mekanism の粉砕機で搬出面を変更する手順](astral-crusher.md)では、専用サーバーに接続した実クライアントの GUI と、サーバー側の設定・チェストの中身を照合する。
