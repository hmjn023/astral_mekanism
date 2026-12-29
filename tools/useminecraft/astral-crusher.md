# Enchanted Crusher の搬出面を GUI で変更する

UseMinecraft の実機検証例。Minecraft 1.21.1 / NeoForge 21.1.244 の専用サーバーと、Astral Mekanism & Energistics 1.8.4 の配布 JAR を入れたクライアントを使う。テスト用の新規ワールドで、GUI スケールを 2、ウィンドウを 960×700、表示言語を英語にした。別の画面サイズではスクリーンショットで座標を取り直す。

## テスト設備

ここではスーパーフラットの使い捨てワールドを使い、`AstralJavaTest` は接続済みのテストプレイヤー名。専用サーバーのコンソールで以下を実行する。

```mcfunction
gamemode creative AstralJavaTest
forceload add 38 38
setblock 38 -57 38 astral_mekanism:enchanted_crusher[facing=east]
setblock 38 -56 38 minecraft:hopper[facing=down]
setblock 38 -55 38 minecraft:chest
setblock 38 -57 39 minecraft:chest
setblock 38 -57 37 minecraft:chest
setblock 41 -58 38 minecraft:stone
tp AstralJavaTest 41.5 -57 38.5 90 24
data modify block 38 -57 38 energy_containers set value [{container:0,stored:256000000L}]
data modify block 38 -57 38 component_config.config3 set value [I;0,4,0,0,1,0]
data modify block 38 -57 38 component_config.eject3 set value 1b
item replace block 38 -55 38 container.0 with minecraft:sandstone 3
```

加工後の基準は南のチェスト `(38, -57, 39)` に砂6個、北のチェスト `(38, -57, 37)` は空。`data get block 38 -57 39 Items` と `data get block 38 -57 37 Items` で確認する。

## クライアント操作と合格条件

1. `use` で照準先の粉砕機を右クリックして開く。左上の面設定タブ `(280,221)` をクリックする。左の面 `(434,374)` にホバーすると `Left` と `Output` が見える。
2. `click 434 374 left shift` で左の面をクリアする。右の面 `(526,374)` が未設定の状態から左クリック2回で `Output` になる。右側にホバーして `Right` と `Output` の表示を確認する。
3. コンソールから `data get block 38 -57 38 component_config.config3` を実行し、`[I; 0, 0, 4, 0, 1, 0]` を確認する。次に `item replace block 38 -55 38 container.0 with minecraft:sandstone 4` を実行する。
4. 加工後は北に砂8個、南は砂6個のまま。搬入元 `(38, -55, 38)` とホッパー `(38, -56, 38)` の `Items` は両方とも空になる。結果は `data get block` の出力とクライアントのスクリーンショットに残す。
5. `key Escape` で面設定を閉じる。粉砕機の進捗バー `(500,269)` をクリックし、`wait-screen RecipesGui` で JEI が開いたことを確認する。検索欄 `(808,668)` をクリックし、`type sandstone` で候補が絞られることを確認する。
