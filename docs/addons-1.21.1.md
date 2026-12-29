# Astral Mekanism & Energistics の追加アドオン

Minecraft **1.21.1**、NeoForge **21.1.244**、Java **21** 用です。本体、Pattern Machines、Dynamics、The Valine、Cognition はそれぞれ別の JAR です。本体に必要なアドオンだけを追加できます。

## 導入

1. AME 本体の依存 MOD をそろえます。動作確認には Mekanism 10.7.19.85、Applied Energistics 2 19.2.17、クライアントの JEI 19.43.0.395 を使用しました。ほかの必須 MOD とバージョン範囲は[本体の定義](../src/main/resources/META-INF/neoforge.mods.toml)にあります。
2. **本体と、使用する各アドオンを今回の配布物でまとめて更新**してください。以前の 1.21.1 版と同名のファイルにも、パターン連携で使う処理が追加されています。今回の本体には、アイテムの自動搬出で複製が起きる問題の修正、アドオンの操作権限チェック、レシピ再読み込みへの対応も含まれます。
3. 使うアドオンと表の連携先を、サーバーとクライアント両方の `mods/` に入れます。旧バージョンや同じ MOD の JAR を重複させないでください。

| アドオン | 追加する機械 | 確認した連携先 |
| --- | --- | --- |
| Pattern Machines 1.8.4 | 本体の内蔵型機械と、下記アドオンに対応する内蔵型 4 機種 | 本体と同じ AE2、Applied Flux、Applied Mekanistics。下記の 3 本は任意 |
| [Dynamics](https://www.curseforge.com/minecraft/mc-mods/astral-mekanism-energistics-dynamics) 1.0.3 | 圧搾器と乾燥槽が各 3 段階 | [Integrated Dynamics 1.39.1](https://www.curseforge.com/minecraft/mc-mods/integrated-dynamics/files/9626576)、[Cyclops Core 1.30.2](https://www.curseforge.com/minecraft/mc-mods/cyclops-core/files/9626282)、[Common Capabilities 2.11.6](https://www.curseforge.com/minecraft/mc-mods/common-capabilities/files/8859298) |
| [The Valine](https://www.curseforge.com/minecraft/mc-mods/astral-mekanism-energistics-the-valine) 1.0.1 | バリンリアクターと 18 種類の反応 | [Mekanism The Valine 1.21.1-1.0.1](https://www.curseforge.com/minecraft/mc-mods/mekanism-the-valine/files/8530378) |
| [Cognition](https://www.curseforge.com/minecraft/mc-mods/astral-mekanism-energistics-cognition) 1.0.1 | 分子変成台が 3 段階 | [Cognition 2.4.13](https://www.curseforge.com/minecraft/mc-mods/cognition-mod/files/8406272)、GeckoLib 4.9.2 |

既存のワールドはバックアップしてからお試しください。1.20.1 Forge のセーブデータを直接移行する手順は検証していません。

## パターンプロバイダー内蔵型

本体用と共通の `astral_mekanism_patterns-1.8.4.jar` に 4 機種を収録しています。たとえば本体、Pattern Machines、Dynamics を導入すると、本体の内蔵型に圧搾器と乾燥槽が加わります。Pattern Machines を入れずに従来の機械を使うこともできます。

### 作り方

作業台の中央に以下の元の機械を置き、上中央に AE2 のパターンプロバイダー、四隅に自律合金インゴット、残り 3 枠に自律プロセッサを置きます。

| 内蔵型 | 中央に置く機械 | 加工パターンの例 |
| --- | --- | --- |
| 圧搾器 | Dynamics の天体型圧搾器 | 濡れたスポンジ 1 個 → スポンジ 1 個 ＋ 水 50 mB |
| 乾燥槽 | Dynamics の天体型乾燥槽 | 青色のテラコッタ 1 個 ＋ 水 250 mB → テラコッタ 1 個 |
| 分子変成台 | Cognition の天体型分子変成台 | 銅インゴット 1 個 ＋ Cognitive Flux 2 個 ＋ コグニチウム 320 mB → Cognitive Alloy 1 個 |
| バリンリアクター | The Valine のバリンリアクター | バリン3g 100 mB ＋ 核分裂燃料 100 mB → ポロニウム 500 mB ＋ プルトニウム 500 mB。発電分は自動返却 |

### 登録と注文

1. ME ネットワークに機械を接続します。クラフト CPU と、扱うアイテム・液体・化学物質・FE に対応したセルを用意します。上のバリン反応では MEGA Cells の放射性化学物質用セルを生成物ごとに設定しました。
2. 機械画面の本のボタンで JEI レシピを確認し、AE2 で加工パターンを作ります。**注文したいものを出力の先頭**にしてください。たとえば水を先頭、スポンジを 2 番目にすると、テラコッタ 1 個の注文から圧搾器が 5 回動き、乾燥槽が水 250 mB を使えます。
3. 加工パターンを持って機械を右クリックします。画面右のパターンタブや ME パターンアクセス端末からも、1 台につき 36 枚まで登録できます。空の手で Shift ＋ 右クリックすると 1 枚取り出せます。
4. ME 端末から注文します。返却先が満杯の場合は空きができるまで機械が保持します。依頼を取り消すときは、先に AE2 のクラフト状況で中止してから、パターンタブ左のキャンセルボタンで未加工の材料を返却してください。

### 機種別の注意

- 圧搾器と乾燥槽は ME 内の FE を消費します。標準設定では 1 回あたり 4,000 FE です。圧搾器は副産物の成功回数が整数になる単位でまとめて指定します。サトウキビ 2 個から砂糖 10 個、ハチミツ入りの瓶 4 個から砂糖 23 個が例です。出力液体も含めてください。
- 分子変成台は 1 XP につきコグニチウム 20 mB を使います。空容器や使い残したフォーカスは自動で戻ります。複数回分を 1 枚にまとめる場合も、耐久値の足りるフォーカス 1 個を指定できます。耐久力のエンチャントで使用後の状態が変わる場合は、フォーカスを出力欄に指定しないでください。
- バリンリアクターは化学物質 2 種を出力に指定すると、発電分も Applied Flux の FE セルへ送ります。発電量を出力欄に書く場合は、レシピどおりの FE 量を指定してください。燃料の入力順は問いません。

## 動作の確認

- **Dynamics** は Integrated Dynamics の機械式圧搾器と機械式乾燥槽のレシピを使います。基礎型圧搾器に濡れたスポンジを 1 個入れて給電すると、スポンジ 1 個と水 50 mB が出ます。基礎型乾燥槽は青色のテラコッタ 1 個と水 250 mB からテラコッタ 1 個を作れます。
- **The Valine** は燃料 2 種を受け取り、化学物質 2 種とエネルギーを出力します。入力の左右を入れ替えても動作します。レシピは画面中央の矢印から開けます。
- **Cognition** は 1 XP 相当につきコグニチウム 20 mB を使います。中央の入力に銅インゴット 1 個、左下に Cognitive Flux 2 個、タンクに 320 mB を入れると Cognitive Alloy 1 個ができます。圧搾器、乾燥槽、分子変成台のレシピは画面の本のボタンから開けます。

## ビルドとテスト

リポジトリ直下で Java 21 を使い、以下を実行します。

```sh
sh gradlew build
sh gradlew runAddonGameTestServer
sh gradlew runPatternsGameTestServer
sh gradlew runAddonGameTestServer -PwithPatterns=false
sh gradlew runGameTestServer
```

- `build/libs/` に個別 JAR が 5 本、`build/distributions/` に 5 本をまとめた `astral_mekanism-1.8.4-mc1.21.1-neoforge-jars.zip` ができます。後者は展開して使う更新用 ZIP です。外部 MOD は含みません。
- 個別ビルドは `patternsJar`、`dynamicsJar`、`valineJar`、`cognitionJar`、まとめ直しは `addonBundle` です。[アドオン設定](../gradle/addons.gradle)と[Pattern Machines 設定](../gradle/patterns.gradle)でソースセットと依存関係を分けています。
- `runAddonClient` と `runAddonServer` は全アドオン入りの開発環境です。`-PwithPatterns=false` で Pattern Machines を外せます。通常の `runClient`、`runServer`、`runGameTestServer` は本体のみ、`-PwithPatterns=true` で本体と Pattern Machines が動作します。Integrated Dynamics の開発用テストの読み込みに使う Refined Storage は配布時に不要です。
- 内蔵型のデータは `src/patternsDatagen/` のプロバイダーを変更して `sh gradlew runPatternsData` で再生成します。出力先は `src/patterns/generated/resources/` です。`src/addonTest/`、`src/patternsGametest/` のテストと専用レシピは配布 JAR に含まれません。

## 移植元

Takenokoshi 氏の [ame_dynamics](https://github.com/Takenokoshi/ame_dynamics/tree/3aa5e5cf395a64a00b288660647146ec479fc485)、[ame_the_valine](https://github.com/Takenokoshi/ame_the_valine/tree/443369b061daf2bf159e2b714b67797f0638185c)、[ame_cognition](https://github.com/Takenokoshi/ame_cognition/tree/8767bba891bee83e377942f5fd3b7def0ca1387b) を基にしています。各 JAR の `META-INF/` に対応する MIT ライセンスを収録しています。

既存の MOD ID、ブロック ID、レシピ ID を維持しています。元のレシピ名にある `enchanted_dryng_basin` と `conitium` もそのままです。コグニチウムの液体 ID と経験値クリスタルの出力 ID は 1.21.1 の登録先に合わせました。
