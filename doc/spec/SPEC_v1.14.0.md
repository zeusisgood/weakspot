# 弱点破壊 Mod 追加仕様書（v1.14.0・下書き）

**下書き（未確認）。** Mod 1.13.8 に対する**マイナー**の仕様（2026-12-27 の全体点検の Must fix 6 件と Should fix 1 件への対応に、互換維持コードの削除と頻度制限のない通信への制限を加えたもの）。ここに書かれていないことは、1.13.8 と現行実装のままとする。
この仕様書は `doc/spec/SPEC_v1.14.0.md`。

- 対象: Minecraft 1.12.2 / Forge・1.20.1 / Forge・1.21.1 / NeoForge の 3 つ（決まりどおり同じ PR で）
- 原則: 修正は基本として 3 版全部に適用する。1 つの版だけに触る節は、ほかの版では既にその挙動になっている、または同じ問題がないことを確認したうえで、その理由を節に書く
- 前提: 1.13.8 が `main` に取り込み済み（点検の対象は `main` の `54d04a2`）
- 経緯: 版違い警告は 1.13.6 §4 で「今の形を残す」と決めたが、版の文字列を確かめていないため、消す方に変える（新しい版はクライアントの更新の知らせ `UpdateCheckNotice` で分かる）。Ponytail ultra の全体監査で、Must fix 6 件（シングルプレイでチャージが効かない、stats・村人クエリの頻度制限がない、1.12.2 のアドベンチャーモード収穫・`/weakspot top` の権限・子動物の繁殖待ち、版文字列の未検証）と Should fix 1 件（1.20.1・1.21.1 の重複ファイル）が挙がった。全部を 1 つの版に入れる（ユーザーの判断）。あわせて、互換維持のためだけにあるコード（古いお知らせ翻訳キー、1.12.2 の設定移行、版違い警告、古い保存キー）と、頻度制限のない通信（QueryMessage）を塞ぐ。原因を切り分けられるよう、コミットは節ごとに分ける
- 決めたこと:
  - 破壊的変更は可（互換維持のための遠回りをしない）。通信内容・保存データ・設定キーを変えるので、版は 1.14.0（マイナー）にする（§0）
  - 1.20.1・1.21.1 で重複している 7 ファイルを先に `mojmap/` へ寄せ、後の修正を 1 か所で済ませる（§1）
  - 生き物をキーにした表は、全部「同じオブジェクトか」で比べる表にする（§2）
  - stats 要求・村人クエリ・QueryMessage に頻度制限を入れる（§3）
  - 版違い警告（`HelloMessage`・`VersionCheck`）は検証を足すのではなく、仕組みごと消す（§6）
  - 互換維持の残り（古いお知らせ翻訳キー、1.12.2 の設定移行、古い保存キー `critHits`）も消す（§8）
- 実装の順番（コミットの単位）: §1 → §2 → §3 → §4 → §5 → §6 → §7 → §8 → 版と文書（§9・§10）
- 点検で省いたもの（文書に決定済みとある項目）は、今のまま。他プレイヤー向け表示（他人の弱点マーク・頭上コンボ・ヒット音の共有）は機能として残す

---

## 0. バージョンと互換性

- バージョンを 1.13.8 → **1.14.0**（マイナー）。版を書く 6 か所（`mc1.12.2/build.gradle` の `version`・1.12.2 の `WeakSpotMod.VERSION`・`mc1.20.1/gradle.properties` と `mc1.21.1/gradle.properties` の `mod_version`・1.20.1 と 1.21.1 の `WeakSpotMod.VERSION`）を揃える。あわせて 1.12.2 の `WeakSpotMod.ACCEPTED_VERSIONS` を `"[1.14,1.15)"` に、1.20.1・1.21.1 の `Network.PROTOCOL` を `"1.14"` にする
- **1.13.x とは接続できない**（通信内容が変わるため。§6）。古い設定（1.9.x 以前の形の 1.12.2 `weakspot.cfg`）と古い保存キー（`critHits`）は読まない（§8）
- パッチ違いの警告チャットとサーバーログは出なくなる（§6）
- 遊び方の変更は、不具合の修正として表に出るものだけ:
  - シングルプレイ／LAN のホストで、近接・投擲・弓のチャージと弓・食事の加速が効くようになる（§2）。LAN のゲストも、スロット 1 以外を選んだときに近接・投擲のチャージが消える症状が直る見込み（未実測。§2）
  - 1.12.2 で、アドベンチャーモードの収穫ができなくなり（§4）、非オペレーターが `/weakspot top` を使えるようになり（§5）、弱点で大人になった動物がすぐ繁殖できるようになる（§7）
  - keepInventory でリスポーンしたとき、近接・投擲の溜めが消えるようになる（§2）。今は死んだあとも残る
  - 1.12.2 で、`reset`・`reload` の応答がほかのオペレーターにも届くようになる（§5）

## 1. 1.20.1・1.21.1 で重複している 7 ファイルを `mojmap/` にまとめる

### 1.1 今

- 次の 7 ファイル（計 1,739 行）が `mc1.20.1/` と `mc1.21.1/` の両方にある。`diff` で確かめた差は、import の並びとコメント 2 か所（`client/WeakSpotGuiFactory` の「Forge／NeoForge の標準の設定画面」、`server/EnchantHits` の版の書き方）だけ:

| ファイル | 行数 |
|---|---|
| `client/HudSpot.java` | 270 |
| `client/KindsTab.java` | 267 |
| `client/WeakSpot.java` | 313 |
| `client/WeakSpotGuiFactory.java` | 376 |
| `client/WeakSpotRenderer.java` | 333 |
| `server/EnchantHits.java` | 35 |
| `server/VillagerBreedHints.java` | 145 |

- §3 で `server/VillagerBreedHints` を直すので、先に寄せておくと修正が 1 か所で済む

### 1.2 変更

- 7 ファイルを `mojmap/src/main/java/io/github/zeusisgood/weakspot/` の同じパッケージへ移す（`git mv` で 1.21.1 から移し、1.20.1 の同じファイルを消す）。パッケージは今のまま
- import の並びはどちらか一方に揃える。コメント 2 か所は、版名を書かない書き方に直す（例: 「標準の設定画面」「1.20.1・1.21.1 版はいつも使える」）
- ビルドの設定は変えない（両版の `build.gradle` は既に `mojmap/src/main/java` を読んでいる）
- 移したあと、ほかに 2 版で同じ中身のまま残っている `.java` がないか `diff -rqs` で確かめ、あれば PR の本文に書く（この節では上の 7 本だけを移す）
- `ReleaseFilesTest` などがファイルの場所を決め打ちしていれば、`mojmap/` も見るように直す

## 2. 生き物をキーにした表を、同じオブジェクトで比べる表に替える（3 つの版）

### 2.1 今

- チャージ類（`HeldCharge`・`ThrowCharge`・`BowDraw`・`UseTimeCut`）は、プレイヤー／生き物をキーにした表を、クライアント側（ゲージの表示）とサーバー側（実際の効果）で共用している。コメントには「シングルプレイではクライアントとサーバーのプレイヤーが別のオブジェクトなので、同じ表で別々に持てる」とある（`mojmap` と 1.12.2 の `HeldCharge`、3 版の `UseTimeCut`）
- しかし表は `WeakHashMap` で、キーの比較は `equals()` で行う。バニラの `Entity.equals()` と `hashCode` は entity id だけを比べる（3 版の jar で確認済み）。シングルプレイ／LAN のホストではクライアント側とサーバー側の自分が同じ entity id を持つため、両側が同じエントリを共有する。攻撃・投擲・弓の解放はクライアント側が先にエントリを空にするので、サーバー側にチャージが残らず、効果が不発になる。ゲージは両側の分が足されて 2 倍に見える
- サーバー専用の表（`server/VehicleHits` の `BOOSTS`、`server/AnimalHits` の `WOOL_HITS`・`TRADE_HITS`）も同じ `WeakHashMap` だが、こちらで古いエントリを引き継ぐ事故は確認できていない（乗り物・羊・村人はリスポーンやディメンション移動で entity id を引き継がない）。全 25 か所を替えるのは、形を 1 つに揃えて将来の移植で同じ間違いを持ち込まないため
- LAN のゲストでも同じ共有が起こりうる: プレイヤーの tick のイベントはクライアントにある他のプレイヤーの複製でも出るため（Forge 1.12.x・NeoForge のパッチで確認済み）、ホストのクライアントがゲストの複製を tick し、スロット 1 以外を選んだゲストの近接・投擲のチャージが毎 tick 消える（症状自体は未実測）

### 2.2 変更

- 生き物（`Entity`・`Player`・`LivingEntity`・1.12.2 の `EntityPlayer`・`EntityLivingBase`）をキーにした `WeakHashMap` を**全部**、Guava の `new MapMaker().weakKeys().makeMap()` に替える。対象は 25 か所（1.12.2 が 8・1.20.1 が 8・1.21.1 が 8・`mojmap` が 1）:
  - `HeldCharge`（`mojmap`・1.12.2）、`UseTimeCut`・`ThrowCharge`・`BowDraw`（3 版。`BowDraw` の表は 1.20.1・1.21.1 が 3 つ、1.12.2 が 2 つ）
  - `server/VehicleHits`・`server/AnimalHits`（3 版）
- `MapMaker().weakKeys().makeMap()` は、キーを同じオブジェクトか（`==`）で比べ、弱いキーで持ち、スレッドセーフ。`Collections.synchronizedMap(...)` の包みは外す。同期なしの `WeakHashMap`（サーバー専用の表）も同じ形に揃える
- 「別のオブジェクトなので同じ表で別々に持てる」のコメントは、同一性で比べるから別々に持てる、という書き方に直す
- Guava は 3 版とも実行時に同梱されている（1.12.2 が 21.0、1.20.1 が 31.1、1.21.1 が 32.1.2。1.12.2 の jar の `MapMaker` にも `weakKeys()` と `makeMap()` があることを確認済み）。自前の同一性マップは書かない
- 再発防止: main ソースに `WeakHashMap` があれば落ちるテストを、`LangFilesTest` の隣（`mc1.12.2/.../resources/`）に足す（約 10 行。`common/src/test` だと同じ検査が 3 回流れる）。将来の移植で `WeakHashMap<Player,…>` が増えたら、テストが赤くなって気づける。動きは §11 の実機確認（シングルプレイのチャージ）で確かめる

## 3. クライアントからの要求に頻度制限を入れる（3 つの版）

### 3.1 今

- stats 画面を開くと `StatsRequestMessage` が送られ、サーバーは `ServerStats.message` で応える。その中の `Leaderboard.ranking(server, TARGET)` は、オンラインの全員について `update`（累計の NBT 読み込み）をしてから、過去に参加した全員を並べ替える。要求の頻度に制限がないので、改造したクライアントが送り続けると、その計算が tick の時間を食う（点検の見積もり: 300 人で 1 回約 0.5ms。数千回／秒で tick の 50ms を埋める）
- 村人の繁殖ヒント（`server/VillagerBreedHints.onQuery`。§1 の後は新しい 2 版は `mojmap`、1.12.2 は各版）は、同じ文の再送を 20 tick 止める仕組みがあるが、その判定は `reasons()`（48 ブロック以内の空きベッドの検索と相手の検索）の**後**にある。問い合わせの頻度自体に制限がない
- `QueryMessage`（動物・機械・釣りの問い合わせ）にも頻度制限がない。改造したクライアントが送り続けると、サーバーは毎回状態計算と `StateMessage` の返信をする
- 正規クライアントの送信間隔は、動物の問い合わせが対象ごとに 5 tick（`client/AnimalStates` の `QUERY_INTERVAL_TICKS`）、stats は画面を開く・設定から戻るたびに 1 回（`client/StatsScreen.init`）。ただし `init` はウィンドウのリサイズでも走るので、ドラッグリサイズのたびに要求が送られる。stats の要求が落ちると再送されず、画面が空欄のままになる

### 3.2 変更

- 既存の `common/HitBudget`（4 回分まで貯められる。`BURST = 4`）を、プレイヤーごとに stats 用と村人用で 1 つずつ持ち、間隔 **20 tick** で `tryUse` する。通らなければ黙って捨てる（返事を送らない）
  - stats: `StatsRequestMessage` の処理の冒頭（リセットの前）。リセットも同じ予算を通る（画面を開く・リセット・設定から戻る、はバースト 4 回分で吸収する）
  - クライアント側でも、stats の要求の送信を `StatsScreen.init` から `open()` へ移す（3 版とも各 1 行）。リサイズで走る `init` では送らなくなり、予算を使い切って開き直しやリセットが黙って落ちるのを防ぐ。設定画面から戻ったときの取り直しはなくなる
  - 村人: `VillagerBreedHints.onQuery` の冒頭、`reasons()` の前。今の再送止め（`LAST_TEXT`・`LAST_TICK`）はそのまま残す
  - QueryMessage: `ServerThread.run` の中の冒頭で、プレイヤー単位の予算（間隔 **1 tick**・バースト 4）を通す。命中時は間隔を無視して即問い合わせる経路があるため、これより厳しくすると通常の問い合わせを捨てる
  - 時刻はサーバーの tick 数を使う（版ごとの取り方は実装のときに確かめる）。予算の表は UUID をキーにし、掃除はログアウト時のみ（`HitGate.forgetAll` の `Leave.LOGOUT` の所に足す。リスポーン・ディメンション移動では消さない）
  - 間隔を 20 tick より厳しくしない理由: stats の要求が落ちると画面が空欄のままになるため。持続は毎秒 1 回／人までに抑える
- `doc/architecture.md` の「クライアントを信じる範囲」に、頻度制限（stats・村人・QueryMessage）を短く足す

## 4. 1.12.2 の収穫で、アドベンチャーモードと保護を確かめる

### 4.1 今

- 1.12.2 の `server/HarvestHits.harvest` は、壊す前に `new BlockEvent.BreakEvent(...)` を作ってイベントバスに投げるだけ。保護 Mod の中止は効くが、アドベンチャーモードの判定は入らない
- 1.20.1・1.21.1 はローダーの壊すときのフック（`ForgeHooks.onBlockBreakEvent` / `CommonHooks.fireBlockBreak`）を通していて、アドベンチャーモードでも止まる（1.20.1・1.21.1 のフックも同じ判定であることをソースで確認済み）

### 4.2 変更

- 1.12.2 のその 2 行を、Forge の `ForgeHooks.onBlockBreakEvent(world, player.interactionManager.getGameType(), player, pos)` に替える。止められたら `false` を返す（ヒットにも数えない。今と同じ）
- Forge 1.12.x の `ForgeHooks.onBlockBreakEvent` はアドベンチャーモードの判定と `BreakEvent` の発行の両方をし、止められると -1 を返してブロックを送り直す（ソースで確認済み）。クリエイティブで剣を持っていると止まる点も、新しい 2 版と同じになる

## 5. 1.12.2 で非オペレーターが `/weakspot top` を使えるようにし、コマンド応答の範囲を揃える

### 5.1 今

- 1.12.2 の `server/WeakSpotCommand` は、`getRequiredPermissionLevel()` が 0 で、`execute` の中で `top` 以外をオペレーター（レベル 2）に限っている。`doc/play.md` にも「OP でなくても使えます」とある
- しかし `checkPermission` を上書きしていないので、既定の判定（`canUseCommand(0, name)`。tell・help・me・trigger 以外は非オペレーターで false）が非オペレーターをコマンド自体から弾く（ソースで確認済み）。シングルプレイでチート無効の持ち主も使えない
- タブ補完（`getTabCompletions`）は、今は全サブコマンド（`stats`・`reset`・`reload`・`top`）をだれにでも返す
- コマンド応答の範囲が版で違う: 新しい 2 版は `reset`・`reload` の応答を `sendSuccess(..., true)` でほかのオペレーターにも流し、1.12.2 は実行者本人だけに送る

### 5.2 変更

- `checkPermission` を上書きして常時 `true` を返す（`client/BugCommand` の既存の形に合わせる）
- オペレーター限定は `execute` 側の判定（`canUseCommand(ADMIN_LEVEL, ...)`）がそのまま守る。`top` 以外の実行が非オペレーターで止まることを、実装のときにコードで確かめる
- タブ補完は、非オペレーターには `top` とそのカテゴリだけを返し、オペレーターには今までどおり全部を返す（プレイヤー名の補完もオペレーターだけ）
- 新しい 2 版のコマンド（`mojmap` の `server/WeakSpotCommand`）は変えない。`top` には権限の条件（`requires`）がなく非オペレーターでも使え、オペレーター限定のサブコマンドは条件付きで登録されているため、タブ補完にも出ない
- 応答の範囲は新しい 2 版に揃える: 1.12.2 の `reset`・`reload` の応答を、バニラの管理コマンドの慣習（`notifyCommandListener` でほかのオペレーターにも知らせる）に合わせて流す。管理操作の記録がほかのオペレーターにも残る形にする。`notifyListener` の宛先は `canSendCommands` でオペレーターに絞られ、本人への返事は `sendCommandFeedback` が有効なときだけであることをソースで確認済み（新しい 2 版と同じ）

## 6. 版違い警告（`HelloMessage`・`VersionCheck`）を消す（3 つの版）

### 6.1 今

- `server/VersionCheck` は、クライアントの版（1.20.1・1.21.1 は接続直後の `HelloMessage`、1.12.2 は Forge が受け取った Mod の一覧）とサーバーの版を比べ、パッチ違いを本人・オペレーターへのチャットとサーバーログで知らせる
- 接続できる範囲自体は `ACCEPTED_VERSIONS`／`PROTOCOL` で同じマイナー同士に制限済みなので、この警告は情報提供のみ。クライアント申告の版文字列は形を確かめておらず、改造したクライアントが改行入りの長い文字列を送ると、サーバーログに偽の行を書け、オペレーターのチャットを埋められる（全体点検の指摘）

### 6.2 変更

- 警告の仕組みごと消す（約 400 行）:
  - 1.20.1・1.21.1: `network/HelloMessage`、登録（`Network`）、接続時の送信（`ClientProxy`）
  - 3 版: `server/VersionCheck` と、ログアウト時の掃除の呼び出し（`HitGate.forgetAll` の `Leave.LOGOUT` の所にある `VersionCheck.forgetOnLogout`）
  - `common/ModVersions` と `ModVersionsTest`: 使うのは `VersionCheck`（3 版）だけであることを確認済みなので、一緒に消す
  - 翻訳キー `weakspot.version.*`（日英）も、ほかに使う所がなければ消す（実装のときに grep で確かめる）。`LangFilesTest` の `weakspot.version.` の条件も一緒に消す
- サーバーの版がクライアントに届く経路（`SyncedSettings.serverVersion`。`/weakspot bug` の環境の欄に使う）はそのまま残す
- `doc/architecture.md` の版違いの記述を、警告がなくなった形に直す

---

## 7. 1.12.2 で、弱点で大人になった動物がすぐ繁殖できるようにする

### 7.1 今

- 1.12.2 の `server/AnimalHits.apply` は、子供の成長が終わるヒットでバニラの `ageUp(-age / 20 + 1, false)` を呼ぶ（大人になったときの処理 `onGrowingAdult` も呼ぶため）。`ageUp` の最後は `if (getGrowingAge()==0) setGrowingAge(forcedAge)` で、餌で進んだ分の成長（`forcedAge`）が年齢に設定される（ソースで確認済み）。そのため、餌を与えたことのある子供は、大人になっても繁殖できるまで待たされる（生まれたてに 1 回餌を与えた場合で約 2 分）
- 1.20.1・1.21.1 は `setAge(0)` に当たる形で、すぐ繁殖できる

### 7.2 変更

- 1.12.2 で `ageUp` の直後に `animal.setGrowingAge(0)` を足し、新しい 2 版と揃える
- `setGrowingAge` は子供の印・値・大きさを変えるだけで `onGrowingAdult` を呼ばないため、後ろに足しても大人になったときの処理は二重に走らない（ソースで確認済み）

## 8. 互換維持の残りを消す

### 8.1 古いお知らせ翻訳キー（3 つの版共通）

- `lang/ja_jp.json`・`lang/en_us.json` の `weakspot.news.1.*` が 46 件×2 言語＝92 行ある。`UpdateNotes` は現在の版のキーしか引かないので、過去版のキーは表示経路がない
- 全部消し、`weakspot.news.1.14.0` だけを足す（§9）。以後は現行マイナー分だけ残す運用にし、`doc/development.md` のリリース手順にその旨を書く

### 8.2 1.12.2 の設定移行

- 今: `WeakSpotConfig.migrate` が、カテゴリ分けの前（1.9.x まで）の形の `weakspot.cfg` を初回起動時に新しい形へ移し、`configVersion` で移行済みを記録する。あわせて、今の設定にない項目をファイルから消す掃除もする（約 140 行、テスト含む）
- 変更: `migrate`・`configVersion`・呼び出し 2 か所・`ConfigMigrationTest` を消す。あわせて使われなくなる `SettingGroups` の `"configVersion"`、日英の `weakspot.general*` の 4 キー、`weakspot-1.9.6.cfg`、`WeakSpotConfig.General` も消す。1.12.2 のみ（新しい 2 版にこの仕組みはない）
- 壊れるもの: 1.9.x 以前の形の設定から直接 1.14.0 へ上げる人の設定は、移行されず既定値に戻る。古いキーが `weakspot.cfg` に残り続ける（実害は見た目のみ）。`doc/config.md` の移行の記述を消す

### 8.3 古い保存キー `critHits`（3 つの版）

- 今: `common/MiningStats.legacySaveKey` が、近接ヒット数の古いキー `critHits` を、新しいキー `meleeHits` がないときに読む（約 25 行、テスト含む）
- 変更: `legacySaveKey` と該当テスト（`MiningStatsTest`・`WireCompatTest` の該当分）を消す
- 壊れるもの: `meleeHits` が書かれる前の版（1.8.x 以前）で最後に保存したワールドを、途中の版を一度も起動せず直接 1.14.0 で開いた場合、近接ヒット数が 0 に戻る。一度でも現行版で起動・保存していれば無事
- あわせて 1.12.2 の `ServerStats.data` にある `rewardHits` の掃除（2 行）も消す（互換のためだけのコード）

---

## 9. 版と文書

- 版を書く 6 か所と接続範囲（§0）を 1.14.0 に揃える
- 前のマイナー（1.13.x）の仕様書 9 本・計 969 行を `doc/spec/` から消す。消す前に、そこにしか書いていない今の挙動を `doc/play.md`・`doc/config.md`・`doc/architecture.md` へ移し、`doc/spec/README.md` の表の 1.13.x の行をタグへのリンクの 1 行にまとめる（`doc/development.md` のリリース手順どおり）
- `CHANGELOG.md`: 「## 1.14.0」に、表に出る変更を書く（シングルプレイ／LAN のチャージ、keepInventory でリスポーンしたときの溜めの消失、1.12.2 のアドベンチャー収穫・`/weakspot top`・子動物の繁殖、サーバー側の頻度制限）。**1.13.x とは接続できないこと**、古い設定と古い保存キーを読まないこと、版違い警告が出なくなることも書く。README（日英）の「最近の更新」も同じ 3 件にし、お知らせ `weakspot.news.1.14.0` を `lang/ja_jp.json` と `lang/en_us.json` に足す（文面は実装のときに決める。古い news キーの削除は §8.1）
- `doc/spec/README.md`: 1.14.0（下書き）の行を足し（下書きを push するとき）、実装に入るときに「（下書き）」を外す。今のマイナーの表記を 1.14.x に直す
- `update.json`: `promos` の 6 つを 1.14.0 にし、3 つの節全部に英語のお知らせの 1 行を足す（「リリースの手順」どおり）
- 通信・保存の形を決め打ちしているテストの期待値を新しい形に作り直す（`WireCompatTest.legacyMeleeKeyIsRead` と `MiningStatsTest` の該当分。`HelloMessage` を決め打ちしたテストはない）
- `doc/architecture.md`:
  - 「クライアントを信じる範囲」に §3 の頻度制限を短く足す。版違いの記述は §6 の形（警告なし、接続範囲のみ）に直す。通信の表の `HelloMessage` の行（119 行付近）と `migrate` の記述（185〜186 行付近）も消す
  - 生き物をキーにした表は同一性で比べる（`Entity.equals` は entity id の比較で、シングルプレイではクライアント側とサーバー側が同じエントリを共有してしまう）ことを、共通の部品か約束事の所に書く
- `doc/roadmap.md` の `spec/SPEC_v1.13.0.md` へのリンク（25 行付近）をタグ `v1.13.8` 向けに直す（1.13.x 仕様書の削除で切れるため）
- 直さない文書: ガイドの本（書いてある遊び方が正しくなるだけ。`/weakspot top` は既に「OP でなくても使えます」とある）・`doc/store/description.md`・`doc/install.md`。ただし実装で遊び方の記述と食い違う所が見つかれば直す。`doc/play.md` は、1.13.x 仕様書の削除に伴う移し（上）に加え、197・268 行付近の「持ち替えるまで保持」を「持ち替える・死亡する・ディメンションを移動すると消えます」に直す（§2 後は死亡でも消えるため）。`doc/config.md` は移しと §8.2 の移行記述の削除の分だけ直す

## 10. `CLAUDE.md` に書くこと

- 「バージョン」の現行を 1.14.0 にし、範囲を `"[1.14,1.15)"`（`PROTOCOL` は `"1.14"`）にする（41 行と 112 行の 2 か所）
- `VersionCheck`・`HelloMessage` の記述（66 行付近）と `weakspot.version.*` の記述（72 行付近）を消す
- `configVersion` を上げて `migrate` で移す決まり（84・87 行付近）を、「設定のカテゴリは移さない（移すと値は既定値に戻るので、マイナーで告知する）」に替える
- 「アーキテクチャの約束事」に 1 行足す: 「生き物をキーにした表は、Guava の `MapMaker().weakKeys()`（同じオブジェクトかで比べる）を使う。`WeakHashMap` は `Entity.equals`（entity id の比較）で比べるので、シングルプレイでクライアント側とサーバー側が同じエントリを共有してしまう」

## 11. 確認すること

- 実装中はローカルで検証する: JDK 8・17・21（`CLAUDE.md` の手順）を用意し、3 版の build とテスト（`common/` のテストを含む）と、1.20.1 の `runServer` 起動確認まで行う。1.12.2 の `runServer` は devcontainer でだけ行う決まりなので、ここではしない
- ローカルで通ったら、Draft PR を push して CI の 3 版の build とテストも通す。ビルドが通らない・テストが赤いときは、直せない理由を添えて止まって報告する
- 差分に Ponytail review と security audit（どちらも新規セッション・コンテキストなし、ツール制限なし）をかけてから PR を出す。マージとリリースはユーザーが行う
- ユーザーに確認してもらうこと（実機）:
  - シングルプレイ: 近接のチャージをためて、ジャンプせずに当てるとクリティカルの音がすること。弓の過剰チャージ・投擲・食事の加速も効くこと。ゲージが 2 倍に見えないこと
  - 1.12.2: アドベンチャーモードで収穫の弱点が効かないこと（サバイバルでは今までどおり収穫できること）
  - 1.12.2: 非オペレーターで `/weakspot top` が使えること。`stats`・`reset`・`reload` は使えず、タブ補完にも出ないこと
  - 1.12.2: 餌を与えた子供を弱点で大人にした直後に、繁殖できること
  - 3 つの版: 統計画面が開いて数字とランキングが出ること。リセット直後の表示が正しいこと。村人を見たときの繁殖ヒントが今までどおり出ること
  - 3 つの版: 動物・機械・釣りを見たときの表示が今までどおり出ること（§3 の QueryMessage 予算）。他プレイヤーの弱点マークの表示が今までどおり出ること
  - 1.13.x のクライアント／サーバーとは接続できないこと。版違いの警告が出ないこと（§6）
  - 3 つの版: ひととおりの弱点（採掘・近接・弓・移動・動物など）が今までどおり出て効くこと（§1 のファイル移動と §2 の表の差し替えの影響がないこと）
