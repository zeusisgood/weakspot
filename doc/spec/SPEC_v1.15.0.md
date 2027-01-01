> **下書き**（ユーザーが「実装」と言うまで実装しない）

# 弱点破壊 Mod 追加仕様書（v1.15.0）

Mod 1.14.0 に対する**マイナー**の仕様（Minecraft 26.3 + NeoForge への移植。4 本目のビルド `mc26.3/` を足す）。ここに書かれていないことは、1.14.0 と現行実装のままとする。
この仕様書は `doc/spec/SPEC_v1.15.0.md`。

- 対象: 既存の 3 つ（1.12.2 / Forge・1.20.1 / Forge・1.21.1 / NeoForge）に、**26.3 / NeoForge 26.3.0.119** を足す。4 つの jar を同じ番号で出し、機能は揃え続ける
- 前提: 1.14.0 が `main` に取り込み済み（`5a981e5`）。調査 2 本（Fabric 26.4.1 と NeoForge 26.3 の見積もり、26.3 の spike）の結果にもとづく。spike のコードは捨てる前提の試作で、この PR には入れない
- 経緯: Issue #63（26.3 への移植の要望。要望者は NeoForge と Fabric の両方を使う）。見積もりの結果、1.21.1 版のローダーまわりがほぼそのまま使える NeoForge 26.3 を先にした（26.4.x の NeoForge はまだ beta）。spike で、AT の照合・`BreakEvent` の後継・26.3 の描画 API でのコンパイルとサーバー起動までを確かめた。**描画の見た目は未確認**（VM で画面を作れなかった）
- 決めたこと:
  - 版は 1.15.0（マイナー。新しい Minecraft の版に対応する節目。1.12.0 の移植と同じ扱い）（§0）
  - `common/` は変えない。26 系の置き場所 `mojmap26/` を作り、26.3 で中身が変わるファイルだけを置く（`mojmap/` の上に重ねる差分だけの置き場所。後で同じ 26.3 の Fabric 版が読めるように）（§1）
  - ローダーのコードは `mc1.21.1/` を元にする（§1・§2）
  - 描画は `SubmitCustomGeometryEvent` + `RenderTypes.debugQuads()`（spike の経路 B）で作り直し、だめなら経路 A（`PrepareRenderBuffersEvent` + `RenderPass`）に切り替える。扇・帯・線の輪は 26.3 の `Draw` の中で四角に組み直し、全部を `debugQuads()` で出す（§4）
  - `mojmap/` の `WeakSpotRenderer`・`WorldBar` の `RenderSystem` の呼び出しを `Draw` 経由に置き換え、この 2 つは `mojmap26/` に写さない（ユーザーの決定。既存のビルドに触るのはこの呼び出しの置き換えだけ）（§4.3・§5）
  - 時刻（`Util.getMillis`）とカメラ（位置・カメラの生き物）も `Draw` を通す（`Draw.nowMillis()`・`Draw.cameraPosition()`・`Draw.cameraEntity()`。各版が自分の API で書く）。`WeakSpotRenderer`・`HudSpot`・`MarkerLook` は `mojmap26/` に写さず、`FallSpot` の写し（`GuiGraphics` のため）にも `Util` の直しは入らない（ユーザーの決定。上の `RenderSystem` と同じコミットで、既存のビルドには呼び出しの置き換えだけ）（§3.1・§4.3・§5）
  - Fabric はこの版の対象外（§8 に、後で使い回せるように残すものを書く）
  - 「ビルドが通り、26.3 サーバーの起動確認が通る」は Phase 2 の終わりの目標。Phase 2 の間の 26.3 の `Draw` は描かない形（ユーザーの決定。§2・§13 の 1）
  - 最初の実機確認で経路 B の見た目が合わなければ、経路 A への切り替えは相談してから行う。A もだめなら止まる（ユーザーの決定。§4.6・§13 の 3）
  - 26.3 にしかない物は 1.15.0 では対象にしない（ユーザーの決定。§0・§13 の 4）
  - NeoForge の下限・開発・動作確認は全部 26.3.0.119（ユーザーの決定。§2・§11・§13 の 5）
- 進め方（段階）:
  - **Phase 0**: この仕様書 → Ponytail review → 理解度の確認（クイズ）→ ユーザーの「実装」
  - **Phase 1**: 骨組み（§1・§2）。この段階だけではコンパイルは通らない
  - **Phase 2**: API の差を埋める（§3）。終わりに、ビルドが通り、mcbuild の 26.3 サーバーの起動確認が通る（26.3 の `Draw` は描かない形）
  - **Phase 3**: 描画の作り直し（§4。一番大きい。`Draw` に中身を入れる）
  - **Phase 4**: 検証（§5・§14）
  - **Phase 5**: リリースの準備（§6）
- ビルドと検証の場所: mcbuild（LXC 115。`~/workspace/tools/mcbuild/build-remote.sh`・`smoke-remote.sh`。JDK 25 と 26.3 のサーバーの起動確認は導入済み）。**Muse の VM では Gradle もサーバーも動かさない**。クライアントの見た目はユーザーの手元でだけ確かめる

---

## 0. バージョンと互換性

- バージョンを 1.14.0 → **1.15.0**（マイナー）。版を書く場所は 6 → **8 か所**（今の 6 か所に `mc26.3/gradle.properties` の `mod_version` と 26.3 の `WeakSpotMod.VERSION` を足す）。1.12.2 の `WeakSpotMod.ACCEPTED_VERSIONS` を `"[1.15,1.16)"` に、1.20.1・1.21.1・26.3 の `Network.PROTOCOL` を `"1.15"` にする
- **1.14.x とは接続できない**（通信内容は変えないが、マイナーを上げるため。同じマイナー同士しか接続しない決まり）
- 既存の 3 版の遊び方は変えない（変更なし）。26.3 版は 1.21.1 版と同じ機能にする（26.3 にしかない新しいアイテム・生き物・ブロックは、1.15.0 では弱点の対象にしない。移植が終わってから一覧にして相談する。`HeldItems` の調べ直しは決まりどおり行う。ユーザーの決定 §13 の 4）
- 保存データ: 26.3 版の統計の保存の形は、1.21.1 版のワールドを 26.3 で開いたときに読めることを目指す（§3.2）。読めなくても止まらずに進め、README と更新履歴に「1.21.1 のワールドの統計は引き継がれない（0 に戻る）ことがある」と書く（ユーザーの決定。§11・§13 の 9）

## 1. 置き場所（Phase 1）

### 1.1 今

- `common/`（MC に依存しない）・`mojmap/`（1.20.1・1.21.1 で同じ中身。main 63・test 4。**ローダーの import は 0**）・各版のビルド
- `mojmap/` は 1.20.1〜1.21.1 の API に依存していて、その一部（約 20 ファイル。`SwordItem` など未確認の分を除く）は 26.3 では同じ中身にならない（`GuiGraphics`・NBT など。§3・§4）。`RenderSystem`・`Util`・カメラの違いは `Draw` で吸収するので、この数に入らない（§4.3）

### 1.2 変更

- **`mc26.3/`**（新規）: `mc1.21.1/` を写して作る（`mc1.21.1/` は残す）。ローダーに依存するコード（入口・通信・設定・キー・画面・イベントの受け口・`Draw`）を置く
- **`mojmap26/`**（新規）: **26.3 で中身が変わるファイルだけ**を置く（`mojmap/` と同じパッケージ・同じファイル名で、26.3 の API に合わせて直したもの。ユーザーの決定。全部は写さない）。`mojmap/` のうち §3.1・§4 の API に当たるのは 63 のうち約 20（`SwordItem` など未確認の分を除く。`GuiGraphics` の 14・NBT の 4（`SleepSpot`・`SleepHits`・`StatsNbt`・`WeakSpotCommand`）・村人の import の 2（`VillagerTrades`・`VillagerBreedHints`）。`Identifier` の 6 は全部 `mc1.21.1` の側）で（`Draw` を通す `WeakSpotRenderer`・`WorldBar`・`HudSpot`・`MarkerLook` は入らない。`FallSpot` は `GuiGraphics` のため入る）、残りの約 43 は `mojmap/` の 1 か所のまま 3 つのビルド（1.20.1・1.21.1・26.3）で共有する。**ローダーの import を 0 に保つ**（`net.neoforged` を書かない。後で Fabric 版が同じものを読むため）。`mojmap/` は 1.20.1・1.21.1 のまま変えない
- `mc26.3/build.gradle`: `Sync` のタスクで `mojmap/src/main/java` を `build/generated/mojmap26/main` に写し、その上に `mojmap26/src/main/java` を重ね（同じパスは `mojmap26/` が勝つ）、それを `srcDir` にする。Gradle の `exclude` では分けられない（`mojmap/` と `mojmap26/` のファイルのパスが同じため）。test も同じ形で、出力は別の `Sync` で `build/generated/mojmap26/test` に置く（`main` と `test` は兄弟にし、入れ子にしない。`Sync` は自分のソースにないファイルを消すので、`test` を `main` の出力の中に置くと `main` の `Sync` が test の写しを消し、逆に残れば JUnit のソースが `compileJava` に混ざる）。ほかに `common/src/main/java`・`common/src/test/java` をソースで読む
  - `srcDir` には**タスクそのもの**を渡す: `sourceSets.main.java.srcDir(tasks.named('syncMojmap26'))`、test も `sourceSets.test.java.srcDir(tasks.named('syncMojmap26Test'))`。`compileJava` に手で `dependsOn` を書かない（書くと `compileTestJava`・ModDevGradle の IDE の同期などほかの読み手が依存を知らず、Gradle 9 は宣言のないタスクの出力の利用をエラーにする。タスクを渡せば Gradle が全部の読み手につなぐ）
  - 同じパスの扱いは明示する: `from(...)` に **`mojmap26/` を先に**並べ、`duplicatesStrategy = DuplicatesStrategy.EXCLUDE`（先に来た方が勝つ）。Gradle 7 以降の Copy・Sync は、戦略を指定しないと同じパスで失敗する。順を逆にすると、エラーなしで `mojmap/` の版が 26.3 の jar に入る
- テストがソースの場所を決め打ちしている所に足す: `ResourceFiles` の探す場所（今は `mc1.20.1`・`mc1.21.1`・`mojmap` を列挙）に `mc26.3/src/main/java` と `mojmap26/src/main/java`。これで `LangFilesTest`（コードの翻訳キー）と 1.14.0 の `WeakHashMap` の検査が 26.3 の分も見る
  - `mojmap26/src/main/java` は、**最初の写しのファイルと同じコミット**で足す（git は空のディレクトリを残さず、`ResourceFiles.mainSources` の `Files.walk` はない場所で例外を投げるので、先に足すと `LangFilesTest` などが赤になる）
- **写しの置き去りを見つける**: `mojmap26/` の各ファイルの先頭に `// base: <元の mojmap のファイルの SHA-256>` を書く。1.12.2 のテストに 20 行ほどの検査を足し、**`mojmap26/` の全体**（main と test。`mojmap26/` がなければ何もしない）を歩いて（`ResourceFiles.mainSources` は `src/main/java` しか歩かず、test の写しを見ないので使わない）、各ファイルについて:
  - `mojmap/` の元のファイルのハッシュと合わなければ、直すべき `mojmap26/` のファイルの名前を出して落とす（元を直したら写しも直し、`base` を書き換える）
  - `mojmap/` に元のファイルがなければ（CLAUDE.md の決まりで、そのファイルを `mojmap/` から各版に戻したとき）、「`mojmap26/` のこのファイルを `mc26.3/` に移してください」と出して落とす（元のない写しは重ねる相手がなく、黙って 26.3 だけのファイルになるため）

## 2. ローダーとビルド（Phase 1）

| 項目 | 1.21.1 | 26.3 | 根拠 |
|---|---|---|---|
| ModDevGradle | 2.0.148 | **2.0.152** | spike のビルド |
| Gradle（ラッパー） | 8 | **9.8.1** | spike のビルド（NeoForge 本体のラッパーと同じ） |
| Java | 21 | **25** | NeoForge 本体の `java_version=25` |
| NeoForge | 21.1.264 | **26.3.0.119** | maven（26.3.0.x の beta の付かない最新） |

- `mc26.3/build.gradle` に `validateAccessTransformers = true` を入れる（AT の名前の間違いをビルドで落とす。spike で 7 件を見つけた設定）
- **アクセストランスフォーマー**: spike で直した 31 項目の版（`weakspot-spike-263/src/main/resources/META-INF/accesstransformer.cfg`）を使う。1.21.1 からの違いは 7 項目:
  - かまど `litTime` → `litTimeRemaining`、`litDuration` → `litTotalTime`、`cookingProgress` → `cookingTimer`
  - `npc.AbstractVillager offers`・`npc.Villager foodLevel`・`countFoodPointsInInventory()I` → パッケージが `npc.villager` に移動
  - `increaseMerchantCareer()V` → 移動し、`(Lnet/minecraft/server/level/ServerLevel;)V` に（呼ぶ所は §3）
  - 採掘のブーストの中心（`ServerPlayerGameMode`・`MultiPlayerGameMode` のフィールド）・`FishingHook`・`PortalProcessor` は全部そのまま残っている
  - 上の改名に合わせて、かまど・村人のフィールドを読むコードの名前と import も直す
- **`BlockEvent.BreakEvent` → `net.neoforged.neoforge.event.level.block.BreakBlockEvent`**（`ServerBoostTracker.onBreak`）。`getPlayer()`・`getPos()`・`getState()`・`setCanceled()` は同じ
  - 新しいイベントは**クライアントでも出る**（`MultiPlayerGameMode` から）。`onBreak` は最初に `ServerPlayer` 以外を弾いているので今のままでよい。同じイベントを聞く所を新しく書くときも、この絞り込みを必須にする（`doc/architecture.md` に書く）
  - 出る場所は今も `ServerPlayerGameMode.destroyBlock` の先頭（道具の耐久が減る前）
- `HarvestHits`: `CommonHooks.fireBlockBreak` は引数が同じで、返り値が `BreakBlockEvent` になっただけ（`.isCanceled()` はそのまま）。`handleBlockDrops` は変わっていない
- `neoforge.mods.toml`: Minecraft と NeoForge の版の範囲を 26.3 に。NeoForge の下限は **26.3.0.119**（開発・動作確認と同じ。1.20.1 の 47.1.32 と同じ形。古いビルドで試す手段がないため。ユーザーの決定 §13 の 5）
- **目標の置き場所**（ユーザーの決定 §13 の 1）: §3 の差（`GuiGraphics`・NBT・`Identifier` など）を直すまでコンパイルが通らないので、Phase 1 には「ビルドが通る」目標を置かない。「ビルドが通り、mcbuild の 26.3 サーバーの起動確認が通る」は **Phase 2 の終わり**の目標にする。そのため Phase 2 では 26.3 の `Draw` を中身のない形（呼ぶ側の形はそのままで、何も描かない）にしてコンパイルを通し、Phase 3 で中身を入れる（サーバーはクライアントのクラスを読まないので、起動確認は描画と関係なく先にできる）

## 3. Minecraft 本体の API の差（Phase 2）

### 3.1 一覧

| 項目 | 当たる所 | 直し方 | 根拠 |
|---|---|---|---|
| `GuiGraphics` → `GuiGraphicsExtractor`（描く前に状態を集める形） | `mojmap` の 14（`BreedHintHud`・`ChargeGauge`・`ComboEffects`・`EnchantSpot`・`FallSpot`・`KindsTab`・`MeleeSpot`・`ScreenSpotKind`・`SoundTab`・`StatsScreenTab`・`StatsTab`・`TargetTab`・`ThrowSpot`・`WeakSpotGuiFactory`）、`mc1.21.1` の 9（`AimSpotKind`・`AimSpots`・`ComboHud`・`Draw`・`FishingSpot`・`MyPresetsScreen`・`ScreenSpots`・`StatsScreen`・`TargetPlay`） | 型の置き換え。文字・四角・アイテムの描き方のメソッド名は**未確認**（実装のときに 26.3 のソースで確かめる）。`HudSpot.beginOverlay` の前提は §4.5 | 1.21.6・26.1 の primer。`RenderGuiEvent`・`ScreenEvent.Render.Post`・`CustomizeGuiOverlayEvent.BossEventProgress` が `GuiGraphicsExtractor` を渡すことは NeoForge 26.3 のソースで確認済み |
| GUI の pose が `Matrix3x2f` に | `mc1.21.1` の `Draw.setPose` と、それを呼ぶ `TargetPlay`・`ComboHud`・`AimSpots`・`FishingSpot`・`ScreenSpots` | 26.3 の `Draw.setPose` は `Matrix3x2f` を受け取り、GUI の頂点は XY だけを変換する（Z は変換しない）。呼ぶ側は `mc26.3` の中で直す（どれも `mc1.21.1` のファイルなので `mojmap26/` は関係しない）。出す先の持ち方は §4.5 | 26.3 のクライアントのソースで確認済み（`GuiGraphicsExtractor.pose()` は `org.joml.Matrix3x2fStack` を返す） |
| `net.minecraft.Util` → `net.minecraft.util.Util` | `mojmap` の 4（`FallSpot`・`HudSpot`・`MarkerLook`・`WeakSpotRenderer`） | `mojmap/` の側で `Util.getMillis()` を `Draw.nowMillis()` に置き換える（1.20.1・1.21.1 の `Draw` は `net.minecraft.Util.getMillis()`、26.3 の `Draw` は `net.minecraft.util.Util.getMillis()`。`getMillis()` は 26.3 にも残っている）。4 つとも `Util` のためには写さない（`FallSpot` は `GuiGraphics` のため写す。§13 の 8） | 26.3 のクライアントのソースで確認済み |
| `GameRenderer.getMainCamera()` → `mainCamera()`、`Camera.getPosition()` → `position()`、`Camera.getEntity()` → `entity()` | `WeakSpotRenderer.java:81`（`getMainCamera()`）・`83`（`camera.getEntity()`）・`89-91`（`getPosition()`） | `mojmap/` の側で `Draw.cameraPosition()`（`Vec3`）・`Draw.cameraEntity()` に置き換え、`Camera` の import をなくす。各版の `Draw` が自分の名前で呼ぶ（26.3 は `mainCamera().position()`・`.entity()`）。写さない（§13 の 8） | 26.3 のクライアントのソースで確認済み（3 つとも） |
| NBT の読み出しが `Optional` を返す | 12（`SleepSpot`・`SleepHits`・`StatsNbt`・`WeakSpotCommand`・`BowDraw`・`BugCommand`・`ToggleKeyHandler`・`SyncedSettings`・`GuideBookGiver`・`Leaderboard`・`RightClickHits`・`ServerStats`） | 既定値付きの読み方に置き換える。統計は `StatsNbt` に閉じているので、形の違いはそこだけで吸収する（1.13.x で分けた目的どおり）。メソッド名は**未確認** | 1.21.5 の primer（要約）。`ValueInput`/`ValueOutput`（1.21.6）に当たる所があるかは**未確認** |
| `ResourceLocation` → `Identifier` | 6（`Network`・`GuideBookGiver`・`MoveHits`・`SpeedModifier`・`VehicleHits`・`WeakSpotAdvancements`） | `Identifier.fromNamespaceAndPath` に置き換える | 26.2・26.3 の primer の例。改名した版は**未確認** |
| キー入力が SDL に・`KeyMapping.Category` | `KindsTab`・`ClientProxy`・`StatsKeyHandler`・`ToggleKeyHandler` | キーの番号を `InputConstants` から取り直す。カテゴリは `RegisterKeyMappingsEvent.registerCategory` で登録する | 26.3 の primer（`KeyEvent` は SDL のスキャンコード）。`registerCategory` は NeoForge 26.3 のソースで確認済み。既定のキー（K など）が同じ物理キーになるかは**未確認**（§14 で実機） |
| `increaseMerchantCareer` に `ServerLevel` の引数 | `server/VillagerTrades.java:47` | サーバー側のレベルを渡す | spike の AT の照合 |
| 村人のクラスのパッケージ移動 | `Villager`・`AbstractVillager` を import する所（`mojmap` の `VillagerTrades`・`VillagerBreedHints`・`BreedHintHud`、`mc1.21.1` の `AnimalTargets`・`AnimalHits`） | import を `npc.villager` に | spike の AT の照合 |
| `PacketDistributor.sendToServer` がない | `network/Network.java:77` の 1 か所だけ（ほかの送る所は全部 `WeakSpotMod.network.sendToServer` を通していて、`mojmap` の `StatsTab`・`AnimalStates`・`MachineBars` も同じ） | `Network.sendToServer` の中を `ClientPacketDistributor` に置き換える。呼ぶ側は変えない | NeoForge 26.3 のソース |
| `RenderPlayerEvent` の型（`AvatarRenderState`・`SubmitNodeCollector`） | `client/OtherCombos`（他プレイヤーの頭上のコンボ） | 文字を `SubmitNodeCollector` に出す形に書き直す。出し方は**未確認** | NeoForge 26.3 のソース |
| 道具の型（`SwordItem`・`AxeItem`）の削除 | `mc1.21.1` の `MeleeCharge.java:44` | 26.3 に残っているか**未確認**。なければアイテムのタグかデータの部品で判定する | 1.21.5 の primer（`DiggerItem` などの削除） |
| 右クリックで動くアイテム | `HeldItems` | CLAUDE.md の決まりどおり、26.3 で右クリックで動くアイテムを調べ直す | — |

- ほかにコンパイルで見つかった差も、この段階で直す。直した項目は PR の本文に一覧で書く

### 3.2 統計の保存（`AttachmentType`）と古いワールド

- 今: `Registration.PLAYER_DATA` は `AttachmentType.builder(CompoundTag::new).serialize(CompoundTag.CODEC).copyOnDeath()`
- 26.3: `serialize` の引数が `MapCodec` になった（NeoForge 26.3 のソースで確認済み）。`CompoundTag.CODEC` をどう `MapCodec` にすれば、1.21.1 で保存した形と同じになるかは**未確認**
- 変更:
  1. NeoForge 26.3 のアタッチメントの読み書き（保存先のキーと入れ子）をソースで読み、1.21.1 と同じ NBT の形になる `MapCodec` を選ぶ（`fieldOf` で 1 段深くなる形は、古いデータが読めなくなるので使わない）
  2. **本物の 1.21.1 のセーブ**から作ったフィクスチャを読んで同じ値が出る単体テストを `mc26.3` のテストに足す。テストは、選んだ `MapCodec` で中身だけを decode するのではなく、**`neoforge:attachments` のタグ全体を NeoForge 26.3 自身の読み込みの入口**（`AttachmentHolder.AsField#deserializeInternal(provider, TagValueInput.create(…))`。中で `input.rawChildOrEmpty("weakspot:player_data")` を `MapCodec` に渡す）に通してから `PLAYER_DATA` を読む（中身だけの decode では NeoForge の入れ子を通らず、ちょうど 1 段深くなる失敗を見逃すため）
     - ただしこの入口は、`NeoForgeRegistries.ATTACHMENT_TYPES` に `weakspot:player_data` が登録済みでないと、ログを出して飛ばすだけ（例外にならず、既定値の空のタグになる）。登録は Mod の読み込みが要るので、今の素の JUnit（ゲームを起動しない）ではできない（NeoForge 26.3 のソースで確認）。ModDevGradle の `unitTest`（テストの JVM で Mod を読み込む形）で動くかを最初に試し、mcbuild で動かなければ、この単体テストは作らず、**§14 の実機の統計の互換（3）で確かめる**（中身だけの decode のテストを代わりにしない）。どちらにしたかを PR の本文に書く
     - フィクスチャは、**ユーザーの手元の 1.21.1 のワールド**（§14 の統計の互換で開くのと同じワールド）の `playerdata/<uuid>.dat` から `neoforge:attachments` の部分だけを取り出してコミットする（mcbuild の起動確認のサーバーは画面なしでプレイヤーが入らないので、統計の `.dat` ができない）（取り出し元の統計の値もテストに書く）。手で書いた「1.21.1 らしい形」の NBT は使わない（書いた人の `MapCodec` の形の推測を確かめるだけになるため）
  3. 実機: 1.21.1 で統計を貯めたワールドを 26.3 で開き、`/weakspot stats` の値が同じこと（§14）
- **止まる条件にしない**（ユーザーの決定。§13 の 9）: 2 と 3 は読めるようにするための確かめで、関門ではない。1.21.1 の統計が 26.3 で読めない（0 に戻る・別の値になる）と分かっても止まらずに進め、そのこと（どちらの確かめで分かったか・どうなったか）を PR の本文と `CHANGELOG.md` に書く（§11）。この変更は仕様書に書いた互換性の変更なので、CLAUDE.md の止まる条件にも当たらない
- 統計のキー（`common/MiningStats.save` / `load`）は変えない

## 4. 描画の作り直し（Phase 3）

### 4.1 今

- `client/Draw`（1.21.1、101 行）が、その場で頂点を組んで描く形（`Tesselator`・`RenderSystem` の合成・深度テスト・カリング・`lineWidth(2.0F)`）。形は `QUADS`・`TRIANGLES`・`TRIANGLE_FAN`・`TRIANGLE_STRIP`・`LINE_LOOP`（`DEBUG_LINE_STRIP`）。`beginShapes(false)` で深度テストを切る
- 呼ぶ所: `mojmap` の `BowSpot`・`EatSpot`・`FallSpot`・`HudSpot`・`ScreenProjection`・`WeakSpotRenderer`・`WorldBar`、`mc1.21.1` の `AimSpots`・`ComboHud`・`TargetPlay` ほか
- ワールドの描画の受け口: `RenderLevelStageEvent` の `AFTER_WEATHER`（`AimSpots`・`ClientWeakSpotHandler`・`FishingSpot`）と `AFTER_LEVEL`（`TargetPlay`）。ヒット判定も `AFTER_WEATHER` で毎フレーム。`ScreenProjection.onFrame` に `event.getModelViewMatrix()`・`getProjectionMatrix()` とカメラの位置を渡す

### 4.2 26.3 の仕組み（NeoForge 26.3.0.119 のソースと javadoc で確認済み）

- ステージは入れ子のクラス。改良された透明度（`useImprovedTransparency()`）が false なら `AfterTranslucentFeatures` → … → `AfterWeather`、true なら `OitTranslucent`（OIT の 3 段階ごとに 3 回出る）
- 「イベントが渡す `RenderPass` を使い、自分で作らない」「バッファのアップロードは `PrepareRenderBuffersEvent` で」（javadoc）。その場で描く今の `Draw` はそのままでは移せない
- 描画の型は `com.mojang.renderpearl.api.*`
- カメラと partialTick は `ExtractLevelRenderStateEvent`（`getCamera()`・`getDeltaTracker()`）で取れる

### 4.3 変更: `Draw` が頂点をためて、後で出す

- **経路 B（本線）**: `SubmitCustomGeometryEvent` で `event.getSubmitNodeCollector().submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> …)` に頂点を出す。`debugQuads` は OIT の pipeline（`OIT_DEBUG_QUADS`）も持つので、透明度の設定に関係なくバニラが切り替える見込み（**見た目は未確認**）。頂点の出し方は今の `VertexConsumer` の形に近い
- **経路 A（控え）**: B で見た目が合わないとき。`PrepareRenderBuffersEvent` で頂点をまとめてアップロードし、`AfterWeather`（`RenderPipelines.DEBUG_QUADS`）と `OitTranslucent`（`RenderPipelines.OIT_DEBUG_QUADS.getPipeline(stage)`）の両方で、渡された `RenderPass` に描く（手本はバニラの `WorldBorderRenderer`）
- **組み立て**: 呼ぶ側の形（`Draw.begin(形)` → `Draw.vertex` → `Draw.end` / `endLoop`）は変えない。26.3 の `Draw`（`mc26.3`）は、`begin`〜`end` の間の頂点を自分の中にため、`end` で四角に組み直して（下の表）、`SubmitCustomGeometryEvent`（ワールド）か `Draw.endShapes`（HUD・GUI。§4.5）でまとめて出す。`beginShapes`〜`endShapes` の間の頂点は GUI の分、外はワールドの分（`mojmap/` で `beginShapes` を呼ぶのは `HudSpot.beginOverlay` だけ）。各 Spot を「頂点の並びを返す関数」に書き直すことはしない（`FallSpot`・`ScreenProjection`・`HudSpot` なども `mojmap26/` に写すことになるため）。経路を A に切り替えるときも直すのは `Draw` だけ
- **ためた頂点を空にする時**: ワールドの図形は、`SubmitCustomGeometryEvent` の受け口の中で集める（今の `AFTER_WEATHER` で呼んでいる描画をここから呼ぶ）。一覧は 2 つ（深度テストありの分は同じ受け口で経路 B に出す。深度テストなしの分は経路 A で、後の `PrepareRenderBuffersEvent` でアップロードし、`RenderPass` のステージで描く。下の表）。**2 つとも、次に集め始める時（受け口の最初）に空にする**。受け口の最後で空にすると、同じフレームで後から読む経路 A の分が消える。最初に空にすれば、一覧が 1 フレームより長く伸びることはなく（一時停止などで出す側が呼ばれなくても古い図形がたまらない）、経路 A は同じフレームの中で後から読める。この順（`SubmitCustomGeometryEvent` → `PrepareRenderBuffersEvent`）は**未確認**（§4.4）。HUD・GUI は一覧をフレームの外に持たない（§4.5）
- 呼ぶ側を `mojmap26/` に写す決まり: **`Draw` で包めない型の違いでコンパイルできなくなったもの**（`GuiGraphics`・NBT など）だけ。`RenderSystem` の状態・時刻・カメラは、`mojmap/` では直接呼ばずに `Draw` を通す（下。`RenderSystem` は、集める時点で状態を変えても後で出すときの描画には効かないため、26.3 では `Draw` が旗に置き換える。時刻とカメラは 26.3 で名前が変わるため）
  - 型: `Draw.begin` は今 `BufferBuilder` を返していて、`com.mojang.blaze3d.vertex.BufferBuilder` は 26.3 にも残っている（26.3 のクライアントのソースで確認済み）。呼ぶ側の変数の型は変わらない。26.3 の `Draw.begin` は `null` を返し、頂点は `Draw` の中の自分の一覧にためる（呼ぶ側は受け取った値を `Draw.vertex` / `end` / `endLoop` に渡し返すだけで、`mojmap`・`mc1.21.1` に `buffer.` を直接呼ぶ所はない）。本物の `BufferBuilder` を作って捨てずに済む
  - 時刻とカメラ（ユーザーの決定。§13 の 8）: `Util` の移動と `mainCamera()`・`position()`・`entity()`（§3.1）は、`mojmap/` の側で `Draw` の 3 つに置き換える。置き換えるのは `WeakSpotRenderer`（81・83・89〜91・102 行）・`FallSpot`（142 行）・`HudSpot`（126・207 行）・`MarkerLook`（59・67 行）で、`WeakSpotRenderer`・`HudSpot`・`MarkerLook` は `mojmap26/` に写さない（`FallSpot` は `GuiGraphics` のために写すが、写しに `Util` の直しは入らない）:
    - `Draw.nowMillis()`: 1.20.1・1.21.1 は `net.minecraft.Util.getMillis()`、26.3 は `net.minecraft.util.Util.getMillis()` を返すだけ
    - `Draw.cameraPosition()`（`Vec3`）・`Draw.cameraEntity()`（`Entity`。`OtherMarkers.visible` に渡す）: 1.20.1・1.21.1 は `Minecraft.getInstance().gameRenderer.getMainCamera()` の `getPosition()`・`getEntity()`、26.3 は `mainCamera()` の `position()`・`entity()` を返すだけ（`mc.getCameraEntity()` への置き換えはしない。同じ値か確かめていないため）
  - `RenderSystem`（ユーザーの決定）: `mojmap/` で直接呼んでいるのは `WeakSpotRenderer`（93〜97 行・168〜171 行の前後の状態。121〜154 行の深度テストの切り替え 4 組）と `WorldBar`（28・34 行の深度テスト）の 2 つだけ。この呼び出しを `mojmap/` の側で `Draw` の 3 つに置き換え、2 つのファイルは `mojmap26/` に写さない:
    - `Draw.beginWorldShapes()` / `endWorldShapes()`: 1.20.1・1.21.1 の `Draw` は今の `WeakSpotRenderer` と**同じ呼び出しを同じ順で**する（始め: カリングを切る・合成・`defaultBlendFunc`・深度の書き込みを切る・線の太さ 2。終わり: 線の太さ 1・深度の書き込み・合成を切る・カリング）。HUD の `beginShapes` とは合成の式と深度の書き込みが違うので、`beginShapes` を使い回さない（振る舞いを変えないため）
    - `Draw.depthTest(boolean)`: 1.20.1・1.21.1 は `RenderSystem.enableDepthTest()` / `disableDepthTest()` を呼ぶだけ
    - 26.3 の `Draw`: `beginWorldShapes` / `endWorldShapes` は何もしない（合成・深度の書き込みなし・カリングなしは `debugQuads()` の pipeline の設定。線の太さは四角の幅。下の表）。`depthTest(false)` は旗を立て、その間の図形を別にためて経路 A の深度テストなしの pipeline で出す（下の表）
    - 既存のビルドに触るのはこの置き換えと、上の時刻・カメラの置き換えだけ（`mojmap/` の 5 ファイル（`WeakSpotRenderer`・`WorldBar`・`FallSpot`・`HudSpot`・`MarkerLook`）と、1.20.1・1.21.1 の `Draw` に 6 つのメソッド。どれも呼び出しの名前を替えるだけ）。コミットは単独で先に入れ、既存の版で確かめる（§5・§10）。`mc26.3/` は置き換えの後の `mc1.21.1/` から写すので、26.3 の `Draw` は中身を書き換えるだけで済む
- 形ごと（全部 `debugQuads()` の四角にする。`Draw` の中だけで組み直すので、呼ぶ側は知らない）:

| 今の形 | 26.3 の `Draw` での組み直し |
|---|---|
| `QUADS` | そのまま |
| `TRIANGLE_FAN` | 切れ目ごとに 1 枚の四角（中心・p_i・p_i+1・p_i+1） |
| `TRIANGLE_STRIP` | 点の組（2 点ずつ）ごとに 1 枚の四角。呼ぶ側は外・内の順に並べる（`WeakSpotRenderer.drawFill` の輪・`ScreenProjection` は o_0・in_0・o_1・in_1 …）ので、四角の角の順は **(o_i・in_i・in_i+1・o_i+1)**（辺に沿って一周する順）。並んだ順のまま (o_i・in_i・o_i+1・in_i+1) にすると、ねじれた蝶ネクタイの形になる |
| `TRIANGLES` | 三角形ごとに 1 枚の四角（p0・p1・p2・p2） |
| `LINE_LOOP`（太さ 2） | 辺ごとに細い四角。輪を閉じるのは 1 か所だけ: `Draw.endLoop` がすでに最初の点を足しているので、組み直しでは最後の点から最初の点への辺を**足さない**（足すと長さ 0 の辺になり、向きを割って NaN になる）。長さ 0 の辺は飛ばす。太さは今の 2 ピクセルに近づける。**幅の向き**: 枠の点はブロックの面の上の 3 次元の点なので、辺だけでは細くする向きが決まらない。ワールドでは、頂点がカメラからの相対座標（辺の中点 = 視線の向き）なので、幅の向き = `cross(辺, 中点)` を正規化したもの。幅の半分 = 1 ピクセルの角度（投影行列から。§4.4 で `ScreenProjection` に渡すのと同じもの）× `|中点|`（全体で 2 ピクセル）。`|cross|` が `|辺|·|中点|` に比べてごく小さい辺（カメラの方を向いた辺。cross が 0 になり、正規化で NaN になる）は飛ばす。GUI では XY 平面の中で辺に垂直な向き、幅は 2 ピクセル（GUI の座標では 2 / GUI の倍率）。この組み直し（純粋な計算）に小さな単体テストを付ける（閉じた輪で辺の数が点の数と同じ・NaN が出ない・同じ点が続いても飛ばす・**原点の方を向いた辺は飛ばし、NaN が出ない**） |
| HUD の深度テストを切った図形（`HudSpot` の `beginShapes(false)`） | OIT と一緒に使えるか**未確認**（`OitPipelineSet.Builder` に内部の `DISABLE_DEPTH_TEST` がある）。だめなら経路 A で深度テストなしの pipeline を使う |
| ワールドの深度テストを切った図形（`WeakSpotRenderer`: 水の向こうの印・透けて見える動物の印・光る輪（水の向こう・透ける分）、`WorldBar`） | `mojmap/` の `Draw.depthTest(false)` で `Draw` の深度の旗を立てる（上の決まり。写しは置かない）。`Draw` は旗の立った図形を別にため、経路 A の深度テストなしの pipeline で出す（経路 B の本線のままでも、この分だけは A の出し方） |

- 採掘の弱点の印（`WeakSpotRenderer.drawFill`・`drawOutline`）は `QUADS` を使わない（塗りは `TRIANGLE_FAN`、輪の形は `TRIANGLE_STRIP`、枠は `LINE_LOOP`）。四角だけ出しても本物の印を確かめたことにならないので、最初の確認（§4.6）は組み直しを入れた本物の印で行う

### 4.4 ヒット判定の置き場所と `ScreenProjection`

- ヒット判定は毎フレームの決まりを守る（tick 単位にしない）。候補は `ExtractLevelRenderStateEvent`（カメラと partialTick がある）。**毎フレーム 1 回だけ出るか（OIT の設定で回数が変わらないか）は未確認**。実装の最初に、1 秒あたりの呼び出し回数をログで数えて確かめる（ユーザーの手元）。`SubmitCustomGeometryEvent` の回数も同じログで数える（1 フレームに 2 回出ると、経路 B の印が 2 回描かれ、半透明の印が濃く見える。受け口の最初に一覧を空にしても、同じ図形を集め直して 2 回出すので防げない）
- `RenderPass` を持つステージ（`OitTranslucent` は 3 回出る）ではヒット判定しない（二重に数えないため）
- `ScreenProjection.onFrame` の行列とカメラの位置の取り方は**未確認**（`LevelRenderState.cameraRenderState.pos` はカメラの位置として spike で使った）。同じ `ExtractLevelRenderStateEvent` で取れるかを確かめる
- `TargetPlay` の `AFTER_LEVEL` は、`ClientWeakSpotHandler` が行列を覚えた後に回すためだけの段（`TargetPlay.java:311-314` のコメント）。`AimSpots` は同じことを同じ段の `EventPriority.LOWEST` でしている（`AimSpots.java:91`）ので、代わりの段は探さず、26.3 では `ExtractLevelRenderStateEvent` を `priority = EventPriority.LOWEST` で受ける
- 26.3 で、1 フレームの中で `SubmitCustomGeometryEvent` が `PrepareRenderBuffersEvent` より先に出るかは**未確認**（§4.3 の一覧を空にする時の前提）。実装の最初に、ソースで呼ばれる順を読み、ログでも確かめる。逆なら、経路 A の分は 1 フレーム遅れて出る（見た目で分かる差かを §14 で見る）

### 4.5 HUD・GUI の上の図形

- 今 HUD・GUI の上の図形を描く所: `ChargeGauge`（`mojmap`）・`ScreenSpots`・`AimSpots`・`ComboHud`・`FishingSpot`・`TargetPlay`（`mc1.21.1`）。どれも `HudSpot.beginOverlay` → `Draw.begin` で、その場の `Tesselator` に描いている。26.3 の `GuiGraphicsExtractor` は先に集めて後で描くので、その場で描く道はなくなる。`SubmitCustomGeometryEvent` はワールドだけなので HUD には使えない
- 変更: HUD・GUI の図形は、`GuiGraphicsExtractor` の自前の要素を出す経路（カスタムの GUI 要素を渡す API。**正確な名前は未確認**、実装のときに 26.3 のソースで確かめる）で出す。中身は §4.3 で組み直した四角を使う（組み直しはワールドと同じ `Draw` の処理）。呼ぶ側の形は変えない
- **出す時は `Draw.endShapes`**: HUD（`RenderGuiEvent.Post`）とコンテナの画面の上のマーカー（`ScreenSpots`。`ScreenEvent.Render.Post`）は別のイベントなので、1 つの一覧と 1 つの出す時では受けられない。`beginShapes`〜`endShapes`（= `HudSpot.beginOverlay`〜`endOverlay`）の間にためた四角は、`endShapes` でその場で 1 つの要素として、受け口の最初に渡された `GuiGraphicsExtractor` に出す（渡し方は今の `Draw.setPose` を使う形など。26.3 の `setPose` は `Matrix3x2f` を受け取り、GUI の頂点は XY だけを変換する。§3.1）
  - 重なりは呼ぶ順で決まる（`AimSpots` の、ゲージの図形 → `AimSpotKind.drawAfterOverlay` の文字の順はそのまま残る。`ScreenSpots` の、画面のスロット・文字の上にマーカーの順も）。一覧はフレームの外に残らない
  - `TargetPlay`・`ComboHud` は `Draw.setPose(null)` を `endOverlay` より**前**に呼ぶ（`AimSpots`・`FishingSpot`・`ScreenSpots` は後）。出す先を `setPose(null)` で消すと `endShapes` で出せないので、出す先は `setPose(null)` で消さず、次の受け口で渡し直すまで持つ
  - `HudSpot` は `Draw.beginShapes` / `endShapes` を呼ぶだけなので、`mojmap26/` に写さなくてよい
- `HudSpot.beginOverlay` / `endOverlay`（カリングを切る）は、`GuiGraphicsExtractor` の形（先に集めて後で描く）では `RenderSystem` を直接触れない見込み。**三角形の向きでカリングされるかは未確認**。塗りが消えたら、頂点の並びを表向きにそろえる（カリングを切る代わり）
- `ScreenSpots` のライティングを切る約束も、26.3 で要るかを確かめる（要らなければ書かない）

### 4.6 見た目の確かめ方

- Claude は確かめられない。段階ごとに jar を渡し、ユーザーの手元で §14 の「実機」の項目を見てもらう（1 日 1〜2 往復の見込み）
- **最初の 1 往復は、本物の採掘の弱点の印（塗り・輪・枠。§4.3 の組み直しを通したもの）と、HUD の図形を 1 つ（溜めのゲージ `ChargeGauge`。§4.5 の経路）**だけ（経路 B）で、改良された透明度のオンとオフの両方を見る。ここで B の見た目が合わなければ、**A への切り替えは相談してから行い**（ユーザーの決定 §13 の 3）、A で同じ確認をやり直すまで残りの形に進まない。A でも合わなければ、push せずに止まって報告する（§9）。HUD の経路が見つからなければ、ワールド側と分けて報告する

## 5. 検証（Phase 4）

- mcbuild で 4 版の build とテスト（`common/` を含む）と、`smoke-remote.sh`（4 版。26.3 は jar があれば起動する作りになっている）
- `build-remote.sh` の jar の回収は 3 版を列挙している（`mc1.12.2 mc1.20.1 mc1.21.1`）。mcbuild 側の `build-weakspot.sh` が `mc26.3` を組むかは**未確認**。どちらもリポジトリの外の道具なので、PR とは別に `mc26.3` を足す
- ユーザーの手元: §14 の「実機」
- 既存の 3 版は、ファイルを触らない（`ResourceFiles`・`ReleaseFilesTest` と版の番号だけ）ことで揃いを保つ。**例外は §4.3 の `Draw` を通す置き換えだけ**（`RenderSystem`・時刻・カメラ。`mojmap/` の `WeakSpotRenderer`・`WorldBar`・`FallSpot`・`HudSpot`・`MarkerLook` と、1.20.1・1.21.1 の `Draw`。ユーザーが認めた。呼び出しの名前を替えるだけで、同じ呼び出しを同じ順でする）。置き換えは単独のコミットにし、そのコミットで 3 版の build・テスト・`smoke-remote.sh` を通す。1.12.2 は触らない。ほかに触っていないことを `git diff --stat` で確かめ、PR の本文に書く

## 6. リリースの準備（Phase 5）

- `update.json`: `promos` に `26.3-latest`・`26.3-recommended` を足し（計 8 つを 1.15.0 に）、`26.3` の節を足す。4 つの節全部に英語のお知らせの 1 行
- `ReleaseFilesTest`: `OTHER_MINECRAFT_VERSIONS` に `"26.3"` を足す。`updateJsonPointsToTheCurrentVersion` は別に `{"1.12.2", "1.20.1", "1.21.1"}` を決め打ちしていて、このままでは `update.json` の 26.3 の節を見ない。ループを `"1.12.2"` + `OTHER_MINECRAFT_VERSIONS` から作る形にし、4 つの節全部を見る（2 つの列挙がずれないように）
- CI（`ci.yml`）の matrix に `mc: '26.3'`・`java: '25'` を足す。`.github/scripts/mc-versions.sh` の `mc_info` に 26.3（`LOADER=neoforge`・`CF_LOADER=NeoForge`・`CF_JAVA="Java 25"`・`CF_TYPE`）。**`CF_TYPE`（版の種類の slug）と `CF_JAVA`（`"Java 25"` という名前の版があるか）はどちらも未確認**。リリースの前に、同じ CurseForge の API（`game/version-types` と `game/versions`）で両方を確かめる。temurin 25 が `setup-java` で取れるかも CI で確かめる
- jar の名前: `weakspot-26.3-neoforge-1.15.0.jar`、表示名: `Weak Spot Mining 1.15.0 for MC 26.3 (NeoForge)`（`doc/development.md` の「版の表記」どおり）
- CurseForge: Actions が 26.3 の jar も上げる。上げるのと公開の判断はユーザー
- Issue #63 への返事の下書き（この内容でよいことはユーザーの決定 §13 の 6。投稿はユーザー）。入れること: NeoForge 26.3 に対応したこと・ダウンロードの場所・Fabric は今回は対象外で、同じ 26.3 で後に検討すること（§8）・既知の制限（あれば）

## 7. 工数（見積もり）

| 段階 | 人日 | 最初に動くビルドに要る分 |
|---|---|---|
| Phase 0（仕様書・review・クイズ） | 0.5 | — |
| Phase 1 骨組み | 0.75〜1.25 | 全部（`RenderSystem`・時刻・カメラを `Draw` に通す置き換えと既存の版での確認 0.25 を含む） |
| Phase 2 API の差 | 1.5〜2 | 全部 |
| Phase 3 描画 | 3.25〜4.25 | 2.25〜3.25（`Draw` の組み直し（線の幅の向きを含む）とそのテスト・深度の旗と深度テストなしの pipeline・採掘の印・ヒット判定・`endShapes` で出す HUD の経路と溜めのゲージ） |
| Phase 4 検証 | 2〜4 | — |
| Phase 5 リリースの準備 | 1〜2 | — |
| 手元の確認の往復の待ち | 0.5〜2 | — |
| **計** | **9.5〜15.5** | **4.5〜6.5** |

- 統計の互換のテストを ModDevGradle の `unitTest` で作れるかを試す分（§3.2 の 2）は Phase 2 の幅に入れる
- 線の幅の向き（§4.3）で増える分と、HUD・GUI の一覧を持たなくなった（§4.5）ことで減る分はほぼ同じなので、Phase 3 の幅は変えない
- `WeakSpotRenderer`・`WorldBar` を写して直す分（Phase 3）が、`mojmap/` での置き換え（Phase 1 の最初）に移る。置き換えは写しより小さいが、既存の版の build と起動確認が加わるので、移る分は 0.25 で計は変えない
- 時刻とカメラを `Draw` に通す分（`mojmap/` の 3 ファイルの呼び出しと `Draw` の 3 つのメソッド）は同じコミットに入り、名前を替えるだけなので 0.25 の中に収める。その分 Phase 2 の写し（`WeakSpotRenderer`・`HudSpot`・`MarkerLook`）が減るが、小さいので Phase 2 の幅は変えない

- 「最初に動くビルド」= ビルドが通り、起動し、シングルプレイで採掘の弱点が動く。「リリースできる品質」= マルチプレイ・設定と統計の画面・全種類・ガイドの本・CI・文書

## 8. Fabric（26.3）に向けて残すもの

- `mojmap26/` にローダーの import を入れない（§1）。描画は、呼ぶ側（`Draw.begin`〜`end`）は `mojmap/`・`mojmap26/`、ため込みとイベントの受け口は `mc26.3` の `Draw`（§4.3）。Fabric 版は自分の `Draw` を書く
- ただし「ローダーの import が 0」だけでは Fabric 版は `mojmap/`・`mojmap26/` を読めない。`mojmap/` はローダーのビルドにしかないクラスを名前で約 30 個参照している（例: `WeakSpotConfig` を 26 ファイル、`SyncedSettings` を 14、`ClientWeakSpotHandler` を 10）。**Fabric のビルドは、同じパッケージ・同じ名前・同じフィールドとメソッドのクラスを用意する必要がある**（これが本当の条件）。今はコードを変えない。Fabric を始めるときに、参照されているクラスとメンバーの一覧を作って見積もる
- 統計の形は `StatsNbt` に閉じる（Fabric の保存の仕組みは別なので、ローダーをまたいだ統計の引き継ぎはしない前提）
- 同じ Minecraft の版（26.3）でやるときだけ `mojmap26/` を使い回せる。Fabric を 26.4.x でやるなら、置き場所をもう 1 つ分けるかを、そのときに相談する
- Fabric 版そのもの（通信・ミックスイン・設定の保存）はこの版でやらない

## 9. リスクと止まる条件

| リスク | 見え方 | 対処 | 止まるか |
|---|---|---|---|
| 描画の見た目（経路 B） | 四角が出ない・半透明の前後が崩れる・OIT で消える | 経路 A への切り替えは相談してから行う（§4.3・§4.6。ユーザーの決定 §13 の 3） | A でも出なければ止まって報告 |
| 統計の互換 | 1.21.1 の統計が 26.3 で 0 になる | `MapCodec` の選び直し（§3.2）。単体テストを作れなければ実機で確かめる | 止まらない（読めなければ PR の本文と更新履歴に書く。README・更新履歴の注意書きは読めても書く。§11） |
| ヒット判定の置き場所 | 照準を素早く動かすと取りこぼす・二重に当たる | 呼び出し回数をログで数える（§4.4） | 毎フレーム 1 回の置き場所が見つからなければ止まって相談 |
| 線の四角・深度テストなしの形 | 枠の太さが違う・壁の向こうで見えない | 線の四角の幅を調整する・経路 A の pipeline（§4.3） | 止まらない（見た目の差として報告） |
| SDL のキー入力 | K などのキーが効かない・別のキーになる | `InputConstants` の番号を取り直す | 止まらない |
| GUI の extractor | HUD の図形を出す経路が見つからない・塗りが消える | 自前の要素の経路を探す・頂点の向きをそろえる（§4.5） | 経路が見つからなければ止まって相談 |
| ビルド・テスト・mcbuild の起動確認 | 赤・`Done (` が出ない | — | **止まる**（CLAUDE.md の止まる条件） |

## 10. コミットと PR の形

- PR は 1 つ（題は「Release 1.15.0: 26.3 + NeoForge に対応」。下書きの間は「Spec 1.15.0: 26.3 + NeoForge への移植」の Draft）。取り込みは 1 回。1.12.0 の移植と同じく、全種類が揃ってから出す
- コミットは段階と種類で分ける（原因を切り分けるため）:
  1. 仕様書
  2. `mojmap/` の `WeakSpotRenderer`・`WorldBar` の `RenderSystem` を `Draw.beginWorldShapes` / `endWorldShapes` / `depthTest` に、`WeakSpotRenderer`・`FallSpot`・`HudSpot`・`MarkerLook` の `Util.getMillis`・カメラを `Draw.nowMillis` / `cameraPosition` / `cameraEntity` に置き換え、1.20.1・1.21.1 の `Draw` に足す（§4.3。既存のビルドに触る唯一のコミット。このコミットで 3 版の build・テスト・`smoke-remote.sh` を通す。`mc26.3/` を写す前に入れ、26.3 が置き換えの後の `Draw` を受け継ぐようにする）
  3. `mc26.3/` を `mc1.21.1/` から写す（中身を変えないコミット。差分を読みやすくする）
  4. `mc26.3/build.gradle` の `Sync` の重ね方（`mojmap26/` は空のまま）
  5. ビルドの設定・AT・`BreakBlockEvent`（Phase 1）
  6. Phase 2 を項目ごと（§3.1 の表の行ごと、統計の互換は単独）。26.3 の `Draw` を描かない形にするのも単独のコミット（Phase 2 の終わりにビルドと 26.3 サーバーの起動確認を通す。§2）。`mojmap/` のファイルを `mojmap26/` に置くときは、写すだけのコミット（先頭の `// base:` の行を含む）と直すコミットを分ける（差分を読みやすくする）。`base` のハッシュの検査（§1.2）と `ResourceFiles` の `mojmap26/src/main/java` は、最初の写しと同じコミットに入れる（先に入れると、ない場所を歩いてテストが赤になる）
  7. Phase 3 を `Draw`（ため込みと四角への組み直し。`LINE_LOOP` の組み直しのテストを同じコミットに）→ 26.3 の `Draw` の深度の旗と深度テストなしの pipeline（`beginWorldShapes` / `endWorldShapes` は何もしない形に）→ 採掘の印と溜めのゲージ（最初の実機確認）→ ほかの種類 → 残りの HUD・GUI の順
  8. 実機確認で見つかった不具合（バグごと）
  9. 版と文書・CI・`update.json`（Phase 5）

## 11. README・doc

- `README.md` / `README.en.md`: 対応する版の表に 1 行（26.3 + NeoForge（26.3.0.119 以降）／開発・動作確認とも 26.3.0.119／備考。§2・§13 の 5）。「最近の更新」を 1.15.0 を含む 3 件に。対応する版の所に「1.21.1 のワールドを 26.3 で開くと、統計が引き継がれない（0 に戻る）ことがあります」の注意書き（英語版も。§0・§3.2）
- `CHANGELOG.md`: 「## 1.15.0」に 26.3 + NeoForge への対応と、**1.14.x とは接続できないこと**、README と同じ統計の注意書き。§3.2 の確かめで読めないと分かったときは、「ことがある」ではなく、引き継がれないこととその中身を書く
- お知らせ `weakspot.news.1.15.0`（日英）を足し、`weakspot.news.1.14.0` を消す（現行マイナー分だけ残す運用）
- `doc/spec/README.md`: 1.15.0 の行を足す（下書きの間は「（下書き）」）。前のマイナー（1.14.x）の仕様書を消し、タグ `v1.14.0` の行にまとめる（消す前に、そこにしか書いていない今の挙動を `doc/play.md`・`doc/config.md`・`doc/architecture.md` へ移す）
- `doc/architecture.md`: 置き場所（`mojmap26/` の役割、ローダーの import を入れない約束、`mojmap/` は `RenderSystem`・`Util.getMillis`・カメラを直接呼ばず `Draw` の `beginWorldShapes` / `endWorldShapes` / `depthTest` / `nowMillis` / `cameraPosition` / `cameraEntity` を通すこと）、26.3 の描画（§4 の経路と、ヒット判定の置き場所）、`BreakBlockEvent` がクライアントでも出ること、26.3 の AT の書き方（Mojang の名前。`validateAccessTransformers`）
- `doc/development.md`: JDK 25・mcbuild での 26.3 のビルドと起動確認、リリースの手順の版の 8 か所・`update.json` の 4 つの節
- `doc/roadmap.md`: 「ほかの版の候補」に 26.3 + NeoForge（済み）と、Fabric 26.3 の見込み（§8）を書く
- `doc/install.md`: 26.3 の入れ方（Java 25 が要ること）
- `.github/ISSUE_TEMPLATE/version_request.yml`: 対応している版の文（日本語・英語の 2 か所）に 26.3 + NeoForge を足し、版の選択肢（dropdown）を 26.3 に合わせて直す
- `doc/store/description.md`: 対応する版を書いている所（3 行目の紹介・59〜61 行目の版の表・70 行目の設定ファイル）に 26.3 を足す。直すので、PR の本文と報告に「CurseForge の説明文を貼り替えてください」と書き、新しい全文を添付する
- 直さない文書: `doc/play.md`・`doc/config.md`・ガイドの本（遊び方と設定は変えない）

## 12. `CLAUDE.md` に書くこと

- 「プロジェクト概要」の対象に **26.3 / NeoForge 26.3.0.119** を足し、「3 つ」を「4 つ」に
- 「開発環境・コマンド」: 26.3 は **JDK 25**、ModDevGradle 2.0.152 + Gradle 9.8.1。リポジトリの形に `mojmap26/`（26.3 で中身が変わる `mojmap/` のファイルだけを置く差分の置き場所。`mc26.3` のビルドが `Sync` で `mojmap/` の上に重ねる。ローダーの import を入れない）と `mc26.3/`。jar の名前 `mc26.3/build/libs/weakspot-26.3-neoforge-<version>.jar`。クラウドのコマンドの行（JDK 25 の入れ方は**未確認**。mcbuild の手順を書く）
- 非公開のフィールド: 26.3 版もアクセストランスフォーマー（Mojang の名前。`validateAccessTransformers` で名前の間違いはビルドで分かる）
- 「バージョン」: 版を書く場所を 8 か所に。「**いつも 3 つの jar**」→「**いつも 4 つの jar**」。`PROTOCOL` を持つ版に 26.3。現行を 1.15.0、範囲を `"[1.15,1.16)"`（`PROTOCOL` は `"1.15"`）
- 「アーキテクチャの約束事」: 「3 つの版で同じ PR で」→「4 つの版で」。`mojmap/` のファイルを直したとき、同じファイルが `mojmap26/` にもあれば、そちらも直し、先頭の `// base: <SHA-256>` を新しい元のハッシュに書き換える（合わないとテストが落ちる）。`mojmap/` のファイルを各版に戻したときは、同じファイルが `mojmap26/` にあれば `mc26.3/` に移す（元がないとテストが落ちる）。**`mojmap/` では版で名前や効き方の違う Minecraft の API を直接呼ばず、`Draw` を通す**（`RenderSystem` → `beginShapes` / `endShapes`・`beginWorldShapes` / `endWorldShapes`・`depthTest`。26.3 では状態を変えても後で出す描画に効かないので、26.3 の `Draw` が旗や pipeline に置き換える。`Util.getMillis` → `nowMillis`、カメラ → `cameraPosition` / `cameraEntity`。足りないものは 4 つの版の `Draw` に足す。`Draw` で包めない型の違い（`GuiGraphics`・NBT など）だけ `mojmap26/` に写す）（`mojmap26/` は 26.3 で中身が変わるファイルだけを置く差分の置き場所。ないファイルは `mojmap/` の 1 か所で共有）。26.3 のワールドの描画は §4 の形（`RenderLevelStageEvent` の `AFTER_WEATHER` の行を、26.3 は `SubmitCustomGeometryEvent` と書き足す。26.3 の `Draw` は頂点をためて四角に組み直して出すので、呼ぶ側は `Draw.begin`〜`end` のまま）。HUD は `GuiGraphicsExtractor`（図形は自前の要素の経路）。`BreakBlockEvent` はクライアントでも出るので `ServerPlayer` に絞る
- 「次の作業」: 現行を 1.15.0（4 つの版）に

## 13. ユーザーに確認してもらうこと（全部決定済み）

1. （決定済み）**Phase 1 の目標**: Phase 1 だけではコンパイルが通らないので、「ビルドが通り 26.3 サーバーの起動確認が通る」を **Phase 2 の終わり**の目標に移す。Phase 2 で 26.3 の `Draw` を中身のない形（描かない）にしてコンパイルを通し、Phase 3 で中身を入れる（ユーザーの決定。§2・§10 の 6）
2. （決定済み）`mojmap26/` は 26.3 で中身が変わるファイルだけを置く差分の置き場所にする（ユーザーの決定。§1.2）
3. （決定済み）**描画の経路の切り替え**: 最初の実機確認（採掘の印と溜めのゲージ）で経路 B の見た目が合わなければ、経路 A への切り替えは相談してから行う。A もだめなら止まる（ユーザーの決定。§4.6・§9）
4. （決定済み）**26.3 で増えた物**: 26.3 にしかない物（新しいアイテム・生き物・ブロック）は 1.15.0 では弱点の対象にせず、移植が終わってから一覧にして相談する（`HeldItems` の調べ直しは決まりどおり行う）（ユーザーの決定。§0）
5. （決定済み）**NeoForge の下限**: 開発・動作確認・`neoforge.mods.toml` の下限を全部 **26.3.0.119** にする（1.20.1 の 47.1.32 と同じ形。古いビルドで試す手段がないため）（ユーザーの決定。§2・§11）
6. （決定済み）**Issue #63 の返事**: §6 の下書きの内容でよい（投稿はユーザー）（ユーザーの決定。§6）
7. （決定済み）`RenderSystem` の呼び出しは `mojmap/` の `Draw` 経由にし、`WeakSpotRenderer`（333 行）・`WorldBar`（54 行）は `mojmap26/` に写さない（ユーザーの決定。Ponytail review 4 回目の 4。§4.3・§5・§10 の 2・§14）
8. （決定済み）時刻とカメラも `Draw` を通す（`Draw.nowMillis()`・`Draw.cameraPosition()`・`Draw.cameraEntity()` を 4 つの版の `Draw` に足し、各版が自分の API で書く。`getMainCamera()`・`getEntity()` も 26.3 で改名されていたので `cameraEntity()` を足した）。`WeakSpotRenderer`・`HudSpot`・`MarkerLook` は `mojmap26/` に写さない（`FallSpot` は `GuiGraphics` のために写す）。既存のビルドには呼び出しの置き換えだけで、7 と同じコミットに入れる（ユーザーの決定。§3.1・§4.3・§5・§10 の 2・§12・§14）
9. （決定済み）**1.21.1 の統計が読めないとき**: 止まらずに進める。読めるようにする努力と確かめ（§3.2 の単体テスト・§14 の実機）は続けるが関門にせず、README と更新履歴に「1.21.1 のワールドの統計は引き継がれない（0 に戻る）ことがある」と書き、読めないと分かったらその事実を PR の本文と更新履歴に書く（ユーザーの決定。§0・§3.2・§9・§11・§14）

## 14. 確認すること

### mcbuild・自動（Claude）

- 4 版の `./gradlew build`（テスト込み。`common/` のテストを含む）が mcbuild で通る。Muse の VM では Gradle を動かさない
- `validateAccessTransformers` で AT の 31 項目が通る
- `smoke-remote.sh` で 4 版のサーバーが起動し、`Done (` が出て、Mod に関係する ERROR がない
- 統計の互換の単体テスト（§3.2 の 2。`neoforge:attachments` 全体を NeoForge の入口に通す形）が通る。ModDevGradle の `unitTest` で作れなかったときは、そのことを PR の本文に書き、実機の統計の互換で確かめる。テストが読めないことを示したら、止まらずにテストを外し（赤のまま残さない）、そのことを PR の本文と `CHANGELOG.md` に書く（§3.2）
- `LINE_LOOP` の組み直しの単体テスト（§4.3。原点の方を向いた辺を飛ばし NaN が出ないことを含む）が通る
- 1 フレームの中で `SubmitCustomGeometryEvent` が `PrepareRenderBuffersEvent` より先に出る（§4.4。ソースとログ）
- ハッシュの検査が `mojmap26/` の test の写しも見ている（test の写しの元を 1 文字変えると落ちることを 1 回確かめる。コミットしない）
- `mojmap26/` のハッシュの検査で、`mojmap/` に元のないファイルを置くと「`mc26.3/` に移す」と出て落ちることを 1 回確かめる（コミットしない）
- `Draw` を通す置き換えのコミット（§10 の 2）で、1.12.2・1.20.1・1.21.1 の build・テスト・`smoke-remote.sh` が通る
- `Sync` の出力（`build/generated/mojmap26/main`）に `RenderSystem`・`Util.getMillis`・`getMainCamera`・`mainCamera` の呼び出しが残っていない（§4.3 の決まり。`mojmap/` で `Draw` を通しているか、`mojmap26/` の写しに持ち込んでいないかをまとめて見る）
- `ReleaseFilesTest`（8 か所の版・`update.json` の 4 つの節）・`LangFilesTest`（26.3 のコードの翻訳キー）・`WeakHashMap` の検査が 26.3 の分も見ている
- `mojmap26/` の全ファイルに `// base:` があり、ハッシュの検査が通る。試しに `mojmap/` の元を 1 文字変えると落ちることを 1 回確かめる（コミットしない）
- 26.3 の jar の中の `mojmap26/` にあるクラスが、`mojmap/` の版ではなく `mojmap26/` の版になっている（`Sync` の順と `EXCLUDE`。§1.2）
- 既存の 3 版のファイルに、版の番号とテストの場所の列挙と、§4.3 の置き換え（`mojmap/` の `WeakSpotRenderer`・`WorldBar`・`FallSpot`・`HudSpot`・`MarkerLook`、1.20.1・1.21.1 の `Draw`）以外の差がない（`git diff --stat`）
- CI の 4 つの build（JDK 25 のジョブを含む）が緑
- 差分に Ponytail review と security audit（どちらも新規セッション・コンテキストなし）をかけてから PR を出す

### 実機（ユーザーの手元の 26.3 クライアント）

- **描画（最初の往復）**: 見ているブロックの面に採掘の弱点の印（塗り・輪の形・枠）が 1.21.1 と同じ形で出る。ビデオ設定の改良された透明度（Improved Transparency）を**オンとオフの両方**で出る。水・ガラス・ステンドグラスの前後で印が正しく見える（後ろに透けたり、前に浮いたりしない）。OIT のオンで印が濃く重なって見えない（ログの `ExtractLevelRenderStateEvent`・`SubmitCustomGeometryEvent` の 1 秒あたりの回数も送ってもらう。§4.4）。扇の切れ目や枠の角にすき間・継ぎ目が見えない。同じ往復で、剣を溜めたときの照準のまわりの溜めのゲージが出て、塗りが消えない
- **ヒット判定**: 照準を素早く動かしても弱点に当たる（1.21.1 と同じ感覚）。1 回で 2 回分当たらない
- **形**: 枠線（線の太さ）・扇形のゲージ・壁の向こうでも見える図形（深度テストなし）が 1.21.1 と同じに見える
- **HUD・GUI**: 照準のまわりのゲージ・コンボ・村人の繁殖ヒント・的当ての表示が出て、塗りが消えない。ゲージの文字がゲージの図形の上に出る（§4.5 の呼ぶ順）。壁の向こうでも見える図形（深度テストなし）が 1 フレーム遅れてずれて見えない（§4.4）。GUI の倍率を変えてもずれない。コンテナの画面の上のマーカー（かまど・醸造台など）が出る
- **キー**: K（種類のメニュー）と統計のキーが効き、キー設定の画面で Weak Spot のカテゴリに並ぶ
- **画面**: 設定画面（Mod の一覧から）・統計画面（数字とランキング）・ガイドの本が開ける
- **全種類**: 採掘・近接（剣・斧の溜め）・弓・クロスボウ・トライデント・メイス・投擲・食事・移動（落下・エリトラ・乗り物・はしご・泳ぎ・ダッシュ）・成長・収穫・機械（かまど・醸造台・ディスペンサー・クラフター）・動物・村人（取引・繁殖）・釣り・睡眠・エンチャント・ネザーゲート・的当てが出て効く
- **統計の互換**: 1.21.1 で統計を貯めたワールドを 26.3 で開き、`/weakspot stats` の値が同じかを見る（関門ではない。違ったら、どうなったか（0 に戻った・別の値）を教えてもらい、PR の本文と `CHANGELOG.md` に書く。§3.2）。開く前に、このワールドの `playerdata/<uuid>.dat` をもらう（§3.2 の 2 のフィクスチャ。ワールドを 26.3 で開くと書き換わるので、先に写しを取る）
- **マルチプレイ**: 26.3 のサーバーに 26.3 のクライアントで入り、他プレイヤーの弱点マーク・頭上のコンボ・ヒット音が出る。1.14.x のクライアント・サーバーとは接続できない
- **既存の 3 版**: 1.12.2・1.20.1・1.21.1 で、ひととおりの弱点が 1.14.0 と同じに出て効く。1.20.1・1.21.1 は §4.3 の `Draw` 経由への置き換えの確認も兼ねて、採掘の弱点の印・水の向こうの印・透けて見える動物の印・光る輪・成長／動物／機械のバー（深度テストなし）・他プレイヤーのマーク・落下の点滅・マーカーの動き（時刻とカメラの置き換え）が 1.14.0 と同じに見える
