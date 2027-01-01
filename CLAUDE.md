# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## プロジェクト概要

Fortnite の「弱点（クリティカル）」採掘を Minecraft に持ち込む Mod。対象は **Minecraft Java Edition 1.12.2 / Forge 14.23.5.2860**・**1.20.1 / Forge 47.1.32**（下限も 47.1.32）・**1.21.1 / NeoForge 21.1.264**・**26.3 / NeoForge 26.3.0.119**（下限も 26.3.0.119）の 4 つ（機能は揃え続ける）。

- 仕様書は `doc/spec/`（一覧は `doc/spec/README.md`。新しい版の仕様書を作ったら、表の一番上に 1 行足す）。置いてあるのは 1.12.0 以降の版ごとの差分だけ（1.11.x はタグ `v1.11.12`、1.10.2 までは、タグ `v1.10.2` の `doc/spec/`）。今の挙動の正本は `doc/play.md`・`doc/config.md`・`doc/architecture.md`（とコード）だけで、仕様書は今のマイナーの経緯と決定の記録。仕様書に書かれていないことは、その前の版と現行実装のまま。置いてある仕様書が実装と違うと分かったら、本文は書き換えずに「（注: 実装では…）」を足す（当時の決定の記録を残す）。**新しいマイナーを始めたら、前のマイナーの仕様書を消す**（タグに残る。同じマイナーの間は本数が増えても消さない。消す前に、そこにしか書いていない今の挙動を `doc/play.md`・`doc/config.md`・`doc/architecture.md` に移す。手順は `doc/development.md` の「リリースの手順」）。
- **この節以外の詳しいことは `doc/` にある**（必要なときに読む）:

| 内容 | 文書 |
|---|---|
| 仕組み（各機能の中身・通信・共通の部品・弱点の種類を足すときに直す所） | `doc/architecture.md` |
| 開発環境の細かいこと（runServer・リフレクションと SRG 名・アクセストランスフォーマー）・**リリースの手順**・配布サイト・画像・ライセンス・ブランチの片付け | `doc/development.md` |
| 今後の予定・保留中の相談（1.11.0・別の版への対応・TODO） | `doc/roadmap.md` |
| 遊び方 / 設定の一覧 / 導入 / 更新履歴 | `doc/play.md` / `doc/config.md` / `doc/install.md` / `CHANGELOG.md` |

- `README.md` は入門だけ（ダウンロード・対応する版・操作・種類の一覧・最近の更新 3 件・文書へのリンク）。`README.en.md` は日本語版と同じ見出しの並びの英語の入口（ダウンロード・対応する版・操作・種類の名前の列挙・最近の更新 3 件・開発者向けの短い節。種類ごとの説明は CurseForge のページ＝`doc/store/description.md` に任せる。最近の更新は英語のお知らせ `weakspot.news.<版>` の 1 行をそのまま使う。ほかの文書は日本語のみ）。対応する版は表（Minecraft・ローダー・開発・動作確認・備考の 4 列。1.12.2 + Forge／14.23.5.2860、1.20.1 + Forge（47.1.32 以降）／47.1.32、1.21.1 + NeoForge／21.1.264、26.3 + NeoForge（26.3.0.119 以降）／26.3.0.119）で書く。
- `doc/play.md` には版の注記（「（1.7.0）」など）を書かない（更新履歴に書く）。
- README・`CHANGELOG.md`・`doc/` の文章は、ひらがなに開きすぎず漢字を適度に使う（例「当てると速くなる」→「当てると各動作が加速」、「変わっていない」→「変更なし」。更新履歴は体言止めでよい）。

## 開発環境・コマンド

- 1.12.2: **JDK 8**、ForgeGradle 3 + Gradle 4.9（Gradle 5 以降の構文は使えない。依存は `compile` / `testCompile`）。1.20.1: **JDK 17**、ForgeGradle 6 + Gradle 8。1.21.1: **JDK 21**、ModDevGradle 2 + Gradle 8。26.3: **JDK 25**、ModDevGradle 2.0.152 + Gradle 9.8.1（1.20.1・1.21.1・26.3 は `implementation` / `testImplementation`）。
- リポジトリの形: `common/`（版に依存しない計算。各版のビルドがソースで読む）・`lang/`（翻訳の正本）・`mojmap/`（1.20.1・1.21.1 で同じ中身のコードとテスト。両方のビルドがソースで読む。Minecraft のクラスを使ってよいが、両方でそのままビルドが通るものだけ。違いが要るようになったら両方の版に戻す。26.3 も読む）・`mojmap26/`（26.3 で中身が変わる `mojmap/` のファイルだけを置く差分の置き場所。`mc26.3` のビルドが `Sync` で `mojmap/` の上に重ねる。ローダーの import を入れない）・`mc1.12.2/`・`mc1.20.1/`・`mc1.21.1/`・`mc26.3/`（各版のビルド）。どれも別々の Gradle のビルド（1 つのマルチプロジェクトにできない）。`doc/` などは直下で全部の版に共通（`doc/development.md` の冒頭）。
- ビルド + テスト（各版のディレクトリの中で）: `./gradlew build` → `mc1.12.2/build/libs/weakspot-1.12.2-forge-<version>.jar`（reobf 済み）・`mc1.20.1/build/libs/weakspot-1.20.1-forge-<version>.jar`（reobf 済み）・`mc1.21.1/build/libs/weakspot-1.21.1-neoforge-<version>.jar`・`mc26.3/build/libs/weakspot-26.3-neoforge-<version>.jar`。テストのみ: `./gradlew test`（作業ディレクトリはリポジトリの直下）。`common/` のテストはどのビルドでも流れる。
- クラウドでは JDK 8 を `apt-get install -y openjdk-8-jdk-headless` で入れ、`cd mc1.12.2 && JAVA_HOME=/usr/lib/jvm/java-8-openjdk-amd64 PATH=/usr/lib/jvm/java-8-openjdk-amd64/bin:$PATH ./gradlew build -q`（Maven Central が 429 なら、30 秒ずつ間をあけて 5 回まで再実行）。1.20.1 は JDK 17（`openjdk-17-jdk-headless`）で `cd mc1.20.1 && JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 PATH=/usr/lib/jvm/java-17-openjdk-amd64/bin:$PATH ./gradlew build -q`。1.21.1 は JDK 21（`openjdk-21-jdk-headless`）で `cd mc1.21.1 && JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 PATH=/usr/lib/jvm/java-21-openjdk-amd64/bin:$PATH ./gradlew build -q`（初回は Minecraft の展開で数分かかる）。26.3 は JDK 25 が要る（クラウドでの入れ方は未確認。手元では mcbuild（`doc/development.md`）でビルドと起動確認をする）。クラウドの環境のネットワーク設定で `maven.minecraftforge.net`・`maven.neoforged.net`・`piston-meta.mojang.com`・`piston-data.mojang.com`・`libraries.minecraft.net`・`resources.download.minecraft.net` を許可しておく（拒否されると 403。許可のしかたと、Gradle が使えないときに `common/` のテストだけ流す方法は `doc/development.md`）。
- 1.12.2 の `runServer` の確認は devcontainer でだけ行う（クラウドでは FML の NPE で落ちるので、しなくてよい。止まる条件にも当たらない）。1.20.1 はクラウドでも起動する（`timeout` 付きで起動し、ログの `Done (` を見る）。やり方とノイズのログは `doc/development.md`。
- クライアントの描画・ヒット判定・体感速度は Claude が検証できない。jar をユーザーのホスト側 Minecraft で試してもらう。
- 非公開のフィールド: 1.12.2 版は、アクセストランスフォーマーではなくリフレクションで、MCP 名 → SRG 名の順に試す（`Reflect`）。3 引数の `ReflectionHelper.findField` は使わない。SRG 名の調べ方と両環境での確かめ方は `doc/development.md`。1.21.1 版はアクセストランスフォーマー（`mc1.21.1/src/main/resources/META-INF/accesstransformer.cfg`。動いているときも Mojang の名前なので、名前の間違いはビルドで分かる）。1.20.1 版もアクセストランスフォーマーだが、動いているときは **SRG 名**なので、AT は SRG 名で書き（`#` の後ろに Mojang の名前）、名前で探すリフレクションは両方の名前を見る（調べ方は `doc/development.md`）。26.3 版もアクセストランスフォーマー（Mojang の名前。`validateAccessTransformers` で名前の間違いはビルドで分かる）。

## バージョン

- 版は `mc1.12.2/build.gradle` の `version`・1.12.2 の `WeakSpotMod.VERSION`・`mc1.20.1/gradle.properties`・`mc1.21.1/gradle.properties`・`mc26.3/gradle.properties` の `mod_version`・1.20.1・1.21.1・26.3 の `WeakSpotMod.VERSION` の 8 か所。必ず揃える（`ReleaseFilesTest`）。**1 つの版だけを直したときも、いつも 4 つの jar を同じ番号で出す**。
- 機能の追加・不具合の修正ごとに**パッチ**。互換性を破るとき（通信内容の変更、古い版で読めない保存データの形式変更、設定キーの削除・意味の変更）は**マイナー**。迷ったらマイナー。通信内容を変えたら必ずマイナー。
- **サーバーとクライアントの両方が要る機能、サーバーから送る文の新しい翻訳キー、メッセージの種類や送り先の追加は、マイナーで行う**（同じマイナー同士しか接続しないので、版を確かめて機能を切り替える仕組みは持たない）。
- 仕様書を書いた変更は、文書だけでも版を上げ、版の番号と仕様書の番号を揃える。仕様書のない文書の手直し（コードのコメントだけの修正を含む）は版を上げない。
- 1.12.2 は `@Mod` の `acceptableRemoteVersions` = `WeakSpotMod.ACCEPTED_VERSIONS`、1.20.1・1.21.1・26.3 は `Network.PROTOCOL`（マイナーの番号）で同じマイナー同士を接続可能にする。マイナーを上げたら両方を書き換え、`CHANGELOG.md`（と README の「最近の更新」）に旧マイナーとは接続できないことを書く。
- jar の名前と配布サイトの表示名の形（`weakspot-1.12.2-forge-<版>.jar`・`Weak Spot Mining <版> for MC 1.12.2 (Forge)`）は `doc/development.md` の「版の表記」。Mod の版はこの節の規則だけで決め、Minecraft の版と数字が重なるかは考えない。
- 現行は **1.15.0**、範囲は `"[1.15,1.16)"`（1.20.1・1.21.1・26.3 の `PROTOCOL` は `"1.15"`）。
- タグと GitHub Release は、`main` に取り込まれたあとに Actions が作る。Claude はタグを付けない。

## リリース

- **手順のチェックリストは `doc/development.md` の「リリースの手順」**（版・CHANGELOG・README の日英のリンクと「最近の更新」・`doc/spec/README.md`・`weakspot.news.<版>`・`update.json` の 4 つの節・説明文・コミットの形・`mc1.12.2/build/release/`）。直し忘れは `ReleaseFilesTest` で CI が赤くなる。
- 仕様書にもとづく作業は、ユーザーの承認を待たずに実装から push と PR まで進める。ただし**止まる条件**（互換性を破る変更が必要、仕様の意図が読み取れない、ビルドやテストが通らない、runServer が起動しない）に当たったら、push せずに止まって報告する。Merge はユーザーが行う。
- 環境のせいでビルドできない（ネットワークの拒否・429 が続く）ときも、push と PR はしない。コードの誤りとは分けて、拒否されたホストと直し方を報告し、ビルドできない間は `common/` のテストだけでも流しておく。
- マイナーを上げる仕様書に書かれた互換性の変更（通信内容、`SyncedSettings`・`StatsMessage` の項目の追加など）は、止まる条件に当たらない。仕様書にない互換性の変更（特に古いワールドの保存データが読めなくなる変更。項目の追加で古いデータを読めるならよい）は当たる。
- `doc/store/description.md` を直した PR では、本文と報告に「CurseForge の説明文を貼り替えてください」と書き、新しい全文を添付する。
- **遊び方（`doc/play.md`）を変えたら、ガイドの本の文章**（`lang/en_us.json` / `lang/ja_jp.json` の `weakspot.guide.<ページ>.title` / `.<小見出し>`）も直す。技術的なこと（設定の名前・値、通信、バージョン）は書かない。1 ページは 14 行・幅 116 ピクセル（日本語で 1 行 12 字くらい、英語で 20 字くらい。題・小見出し・「↩ 目次」を含む）。ページは `GuideBook.CONTENT` に足す（目次は `CONTENTS_PAGES` の章から自動。目次の 1 ページも 14 行まで）。

## アーキテクチャの約束事

**コードに触る前に `doc/architecture.md` の関係する所を読む。仕組みを変えたら、そちらを直す。**

**コードを変えたら、関係する文書を同じ PR で直す**（`doc/architecture.md`・`doc/play.md`・`doc/config.md`・ガイドの本・`doc/roadmap.md`）。直す必要がない文書は、PR の本文に「直さなかった文書と理由」を書く。

- クライアントとサーバーの**両方に Mod が必要**。パッケージは `io.github.zeusisgood.weakspot`。クラス名を文字列で書くのは `@Mod` の `guiFactory` と `@SidedProxy` だけ。
- 弱点の種類は `common/HitKind`（通信は番号なので、足すときは末尾に。`key()` が設定・翻訳キーの小文字の名前）。**種類を足すときに直す所の一覧は `doc/architecture.md`**。的当て（1.11.0）は種類ではなく別の仕組み（`TargetRounds` / `TargetPlay`。種類別の統計・設定・節目に入らない）。
- 成長・収穫・機械・動物の「手が空いている」は、空か、右クリックで何もしないアイテム（`HeldItems`。1.11.0）。**移植のときは、版ごとに右クリックで動くアイテムを調べ直す**。
- **機能を足す・直すときは、4 つの版で同じ PR で行う**（揃え続ける。ユーザーの判断）。版に依存しない部分は先に `common/` に書く。新しい Minecraft にしかない物（ラクダは 1.20.1・1.21.1、メイスは 1.21.1 など）が、その物がある版でだけ対象になるのはよい。
- `common/`（リポジトリ直下）は Minecraft に依存しない純粋な計算だけ（MC クラスを持ち込まない。1.12.2 版を残す限り Java 8 の書き方）。どの版でも同じものを使うので、版に依存しない処理はここに書く。単体テストはここと `compat/`・`config/` の golden テスト。`resources/` のテストはファイルの揃い具合: `LangFilesTest`（日英のキーの一致、設定の全項目に説明、全種類に名前、コードの翻訳キーが翻訳にある）と `ReleaseFilesTest`。`config/SettingNamesTest`（1.12.2 と `mojmap/` に同じ中身）は、自分の版の設定の名前が正本 `common/settings.txt` と一致するかを確かめる（翻訳を確かめるのは 1.12.2 だけなので、名前が揃っていれば全部の版の分を見たことになる）。
- `mojmap/` のファイルを直したとき、同じファイルが `mojmap26/` にもあれば、そちらも直し、先頭の `// base: <SHA-256>` を新しい元のハッシュに書き換える（合わないと `Mojmap26BaseTest` が落ちる）。`mojmap/` のファイルを各版に戻したときは、同じファイルが `mojmap26/` にあれば `mc26.3/` に移す（元がないとテストが落ちる）。
- **`mojmap/` では、版で名前や効き方の違う Minecraft の API を直接呼ばず、`client/Draw` を通す**（`RenderSystem` → `beginShapes` / `endShapes`・`beginWorldShapes` / `endWorldShapes`・`depthTest`。26.3 では状態を変えても後で出す描画に効かないので、26.3 の `Draw` が旗や pipeline に置き換える。`Util.getMillis` → `nowMillis`、カメラ → `cameraPosition` / `cameraEntity`。足りないものは 1.20.1・1.21.1・26.3 の `Draw` に足す）。`Draw` で包めない型の違い（`GuiGraphics`・NBT など）だけ `mojmap26/` に写す。
- `client/` は `@EventBusSubscriber(value = Side.CLIENT)`（1.20.1・1.21.1・26.3 は `value = Dist.CLIENT`）。パケットのハンドラーは専用サーバーでも読み込まれるので、クライアント行きのパケットは `proxy.onXxx` 経由でクライアントのクラスに触る（全部の版）。
- ヒット判定は `RenderWorldLastEvent`（1.20.1・1.21.1 は `RenderLevelStageEvent` の `AFTER_WEATHER`、26.3 は `ExtractLevelRenderStateEvent`。26.3 のワールドの図形は `SubmitCustomGeometryEvent` から呼び、`Draw` が頂点をためて四角に組み直して出すので、呼ぶ側は `Draw.begin`〜`end` のまま）で**毎フレーム**（tick 単位だと素早い照準移動を取りこぼす）。26.3 の `BreakBlockEvent` はクライアントでも出るので、受け口は `ServerPlayer` に絞る。
- 生き物をキーにした表は、Guava の `MapMaker().weakKeys()`（同じオブジェクトかで比べる）を使う。`WeakHashMap` は `Entity.equals`（entity id の比較）で比べるので、シングルプレイでクライアント側とサーバー側が同じエントリを共有してしまう（`EntityMapsTest` が見つける）。
- **サーバーはクライアントから来た数を正にしない**（コンボの数・当てた位置などは比べる・確かめるのに使うだけ）。不正対策の方針（どこまで塞ぐか）は `doc/architecture.md` の「クライアントを信じる範囲」。
- クライアントから来た座標・生き物は、`server/Reach`（読み込み済みか → 届く距離の属性 + 16）で確かめてから読む（読み込まれていない座標を読むと、チャンクの読み込み・生成が走る。採掘の掘り始めのように、バニラのパケットから来るイベントの座標も、ローダーがバニラの確認より前に出すことがあるので確かめる）。
- 統計の保存（NBT のキー）は `common/MiningStats.save` / `load` が正本。各版の `ServerStats` は受け渡すだけ。キーの名前を変えない。
- **HUD に図形を描くときは `HudSpot.beginOverlay` / `endOverlay` を使う**（カリングを切らないと塗りが消える）。GUI の上（`DrawScreenEvent.Post`）に文字や図形を描くときは、ライティングを切ってから描き、終わったら戻す（コンテナ画面は有効のまま来る。1.11.4、`ScreenSpots`）。1.20.1・1.21.1 は HUD が `RenderGuiEvent.Post`、GUI の上が `ScreenEvent.Render.Post` で、図形は `client/Draw`（頂点は `GuiGraphics` の pose を掛ける）。26.3 は HUD・GUI の上が `GuiGraphicsExtractor` で、図形は `Draw.endShapes` で 1 つの GUI の要素として出す。1.20.1 の tick のイベントは `TickEvent`（`phase` で前後を分ける）、通信は `SimpleChannel`。
- 画面の文字列は `lang/en_us.json` と `lang/ja_jp.json` の両方に足す（読みやすさのため 1 行に 1 つの `"キー": "値"`。改行は JSON の `\n`（`\\n` と書かない）。1.12.2 の `.lang` はビルドのときに作る（改行は `\` と `n` の 2 文字にする）。1.20.1・1.21.1 は json をそのまま使う。同じキーの 2 回目は `LangFilesTest` が見つける）。チャットの頭は日英とも `[WeakSpot]`。画面に出る文（案内・チャット・結果の板）は敬語で、体言止めにしない（ガイドの本は 1 ページの字数が限られるので短い書き方でよい）。
- **サーバーからプレイヤーに送る文は翻訳キーで送る**（`TextComponentTranslation`、1.20.1・1.21.1・26.3 は `Component.translatable`。新しいキーはマイナーで足す）。翻訳の値は `%s` / `%1$s` の形だけ（`LangFilesTest` が `weakspot.breed.*`・`weakspot.milestone.broadcast.*`・`weakspot.welcome.*`・`weakspot.target.updateGift` を確かめる。新しい種類の文を足したら、テストの対象にも足す）。
- 画面・チャットに数字を出すときは `String.format(Locale.ROOT, …)` を使う（地域の指定がないと OS の言語の書式になり、ゲームの言語と食い違う）。
- 共通の部品があるものは、それを使う。一覧は `doc/architecture.md` の「共通の部品」。
- **ヒットの間隔は `common/HitBudget`**（設定の間隔ごとに 1 回分戻り、4 回分まで貯められる。1.11.6。全種類が `HitGate.ready` / `mark` / `take` で使う）。最後に受け付けた tick との比較を新しく書かない（ラグでまとめて届いた正しいヒットを落とす）。
- **採掘のブーストは、クリックのたびにクライアントとサーバーの両方で捨てる**（掘る前のヒットと、待ちを 0 にするための当てたブロックは残す。1.11.6。クライアントだけ持ち越すと、クリックし直したブロックがクライアントだけでその場で壊れ、見えない壁になる。サーバーはクリックのたびにブロックの状態も送り直す。`MiningBoost.onLeftClickBlock`・`ServerBoostTracker`）。
- **採掘のヒットは、掘る前のものは予約にして、掘り始めた瞬間に確定する**（1.11.2。予約の時点でコンボ・統計を数えない。`ServerBoostTracker`）。
- **コンボはサーバーの数が正**。クライアントの数がずれたら、サーバーが手の止まったときに本人宛ての `OtherComboMessage` で直す（1.11.3、`ComboSync`。片道だけで、サーバーはクライアントの数に合わせない）。
- **サーバー側の採掘のブーストは時間枠ではない**。破壊速度まわりを変えるときは、クライアント（積算）とサーバー（瞬間判定）の結果が一致するかを確かめる（仕組みは `doc/architecture.md` の「重要」の節）。
- **コードのコメントには、Why / Why not と、型で分からない約束（単位・範囲・どちらの側か）だけを書く**。How の言い直し・版の注記・前の形の説明は書かない（経緯はコミットログ・`CHANGELOG.md`・仕様書にある）。名前で言えることは名前に、振る舞いはテストの名前に（コメントに書かない）。`doc/architecture.md` も同じ。

### 設定の約束事

- `@Config`（`config/weakspot.cfg`）。カテゴリは 2 段（1.10.0）: `server`（`ServerConfig`）／`client`（`ClientConfig`）→ 種類・用途の入れ子のクラス。コードからは `WeakSpotConfig.server.mining.boostMultiplier` の形で読む。**項目の名前は変えない**。設定のカテゴリは移さない（移すと値は既定値に戻るので、マイナーで告知する）。新しい種類の項目は、その種類のカテゴリに。名前から探すときは `WeakSpotConfig.setting(名前)`。コメントの先頭に `[サーバー]` / `[クライアント]` を書き、版の注記は書かない。
- `[サーバー]` の項目でクライアントが使うものは `SyncedSettings` に入れて送り、クライアントは接続中 `ClientSettings.get()` を読む。**受け取った値を `WeakSpotConfig` のフィールドに書き込まない**（`ConfigManager.sync` でクライアントの cfg に保存されてしまう）。サーバーだけが使う項目は送らない。**`SyncedSettings` に項目を足すと通信内容が変わる（マイナー）**。
- 設定画面は、ファイルのカテゴリではなく `common/SettingGroups` のまとめ（種類・用途）で出す（1.10.2）。設定を足すときは、`common/settings.txt`、`SettingGroups` のまとめ、`doc/config.md` のそのまとめの表、日英の lang の名前 `weakspot.<カテゴリ>.<キーを小文字にしたもの>` と説明 `.tooltip` を足す。説明は、サーバーの項目なら「マルチプレイ時、サーバー側設定が優先されます。」で始め、最後の行にファイルのキー（「ファイル: server.mining.boostMultiplier」）。クライアントの項目は断り書きなし（`LangFilesTest`・`SettingGroupsTest` が確かめる）。カテゴリを足したら、その名前 `weakspot.<カテゴリ>` と `.tooltip` も。
- パケットの中身の変更・追加・削除、統計の保存形式（NBT のキー）を古い版で読めなくする変更をしたら、マイナーを上げ、範囲を書き換え、`CHANGELOG.md` に書く。

## ユーザーとの進め方

- ユーザーの要望は短い。「相談」と付いていれば、実装せずに相談から始める（案を表に並べ、おすすめを 1 つ示し、「決めてほしいこと」を番号付きで聞く）。「ラフ」と付いていれば、理解のまとめだけで、ファイルは作らない。
- 「仕様書を書いて」と言われたら、`main` から切ったブランチに仕様書 `doc/spec/SPEC_vX.Y.Z.md` を下書き（先頭に「下書き」の印、`doc/spec/README.md` の行に「（下書き）」）で push し、`main` への PR を **Draft** で作る（題は「Spec X.Y.Z: 〜」、本文は仕様書の要約と「決めてほしいこと」。仕様書の形は既存と同じ: 0. バージョンと制約 / 1.〜 内容 / README・doc / CLAUDE.md に書くこと / ユーザーに確認してもらうこと）。レビューは PR の差分とコメント（またはユーザーが渡すレビューのファイル）で行い、直しは同じブランチに push する。PR のコメントは、ユーザーに「見て」と言われたときに読む。
- 下書きの仕様書は、ユーザーが「実装」と言うまで実装しない。「実装」と言われたら、同じブランチに実装を積み、下書きの印を外し、PR の題を「Release X.Y.Z: 〜」、本文を「変えたこと・試してほしいこと・直さなかった文書」に書き換えて、Draft を外す（取り込みは 1 回）。
- 色を提案するときは、必ずカラーコードを付ける（例 `#55CCFF`）。
- **速さの上限は基本的に付けない（ユーザーの方針）**。上限が要りそうなときは、黙って付けずにユーザーに聞く。
- ユーザーは vi に慣れていない。conf などを直してもらうときは、vi の使い方を簡単に添える（`/キー名` で検索 → `n` で次へ、`cw` で単語を書き換え → `Esc`、`:wq` で保存して終わる、`:q!` で保存せずに終わる）。
- **ブランチと PR**:
  - **PR の本文・コミット・Issue や PR のコメントには、公開してよい情報だけを書く**（リポジトリは誰でも見られる）。セッションの URL（`claude.ai/code/session_…`）・手元のファイルの場所は書かない。コミットの最後は `Co-Authored-By:` の行だけ、PR の本文の最後は `Generated with Claude Code` の 1 行だけにする。
  - **コミットの件名は中身の要約（と仕様書の節）。仕様書に書いていない理由（不具合の原因・レビューで直した理由・やり方を選んだ理由）は、本文に 1〜3 行で書く**。
  - 長く残すブランチは `main` だけ。作業は `claude/…` のブランチで。`main` への直接の push は禁止（Claude は push しない）。
  - 仕様書の Draft の PR は、仕様書を push した時点で作る。それ以外の PR は、`main` に渡せる状態になったら（リリースのあと。文書だけの変更でも）、Claude が `main` への PR を作ってよい。本文は、変えたこと・試してほしいこと。
  - CI（`ci.yml` の `build`）の成功が Merge に必須。**自分が作った PR の CI が赤くなったら、原因を直して push する**。
  - **PR を出したあとは見張らない**（PR の通知の購読・定期の確認の予約をしない。ユーザーの方針）。CI の結果は、ユーザーに聞かれたときと、次の作業を始めるときに確かめ、赤なら直す。
  - ユーザーが「Create a merge commit」で取り込み、取り込んだブランチは GitHub が自動で消す（想定どおり）。**作業ごとに、始めるときに `main` から新しい名前のブランチを切る**（名前は `claude/<内容が分かる英語>`。例 `claude/combo-sync-1.11.3`・`claude/docs-match-code`。セッションに割り当てられた名前は使わない）。取り込まれたブランチを同じ名前で作り直したり、取り込み済みの PR を使い回したりしない。
  - Dependabot の更新 PR は、CI が緑ならユーザーが Merge してよい。赤なら Claude が原因を調べる。
  - ブランチを消すのはユーザー。Claude は候補の一覧と削除のコマンドを渡す（判定の仕方は `doc/development.md` の「ブランチの片付け」）。
- リリースしたら、4 つの jar を `mc1.12.2/build/release/` にコピーしてユーザーに添付し、PR のリンクと「試してほしいこと」の箇条書きを渡す。

## 次の作業

現行は 1.15.0（1.12.2 + Forge・1.20.1 + Forge・1.21.1 + NeoForge・26.3 + NeoForge）。**これからも対応する版を増やす予定**（ユーザーの方針）。どの版にするか・版を足すときに決め直すこと（`mojmap/` の分け方など）は `doc/roadmap.md` の「ほかの版の候補」。版で違う所は、違い方ごとに小さなクラスに分けておく（新しい版がその部分だけを書けば済むように）。
