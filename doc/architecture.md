# 仕組み（開発者向け）

[← README に戻る](../README.md)

コードの地図と、コードを読んでも分からないこと（理由・バニラを調べた結果・互換性）だけを書きます。処理の中身（How）はコードとそのコメントを、遊び方は [play.md](play.md)、設定の一覧は [config.md](config.md)、約束事は [../CLAUDE.md](../CLAUDE.md) を見てください。仕組みを変えたら、ここも直します。


## 全体

- 想定する規模: 1 つのサーバーに**数百人**まで（ユーザーの判断。1.13.8）。プレイヤーごと・ヒットごとの処理は、この人数で tick の時間に響かない作りにする。数千人の規模は、プロキシで多数のサーバーに分ける形になり（Forge・NeoForge の 1 つのサーバーで数千人は現実的でない）、この Mod の記憶はサーバーごとなので、この前提に含まれる。

- ディレクトリ: `common/`（リポジトリ直下）は Minecraft に依存しない純粋な計算で、各版のビルドがソースで読む（Gradle 4.9 と移植先の Gradle 8 は 1 つのマルチプロジェクトにできないため）。翻訳の正本は `lang/*.json`（改行はバニラと同じく JSON の `\n`。ただしアイテムの説明（ロア）は改行で分かれない（Mojang のバグ MC-269003）ので、ロアに使うときは 1 行ずつ足す）、1.12.2 のビルドは `mc1.12.2/`（`.lang` は `generateLang` が作る。1 行 1 キーなので値の改行は `\` と `n` の 2 文字にし、Forge の設定画面が説明を読むときに改行へ戻す。`キー.name` もあるキーは書き出さない: 1.12.2 のアイテム名は内部名を翻訳した結果に `.name` を付けて引くので、新しい版用の内部名のキーがあると「弱点の的.name」になる）、1.20.1・1.21.1 のビルドは `mc1.20.1/`・`mc1.21.1/`（json をそのまま使う）。`mojmap/`（リポジトリ直下）は 1.20.1・1.21.1 で同じ中身のコードとテストで、両方のビルドがソースで読む（どちらも Mojang の名前で書くので、同じ物をそのまま使える。下の「mojmap/ の約束」）。以下のパッケージ名は `io.github.zeusisgood.weakspot` からの相対。クラスの名前と分け方はどの版でも同じにしてある（読み比べやすくするため）。版で違う所は、下の「1.20.1 版・1.21.1 版」にまとめる。
- `common/`: Minecraft に依存しない純粋な計算。クライアントの部品でも Minecraft のクラスを使わないもの（`TimedBoost`・`QueryThrottle`）と、設定の値の型・表（`HitSound`・`ComboPosition`・`SettingGroups`）もここ。テストは各版のビルドで流す（同じテストが 4 回流れるのは、4 つの JDK で通ることの確認になるので、そのままにする）。設定の一覧の正本 `common/settings.txt`（「`ServerConfig.Mining.boostMultiplier`」の形）は、1.12.2 と `mojmap/` の `config/SettingNamesTest`（同じ中身。`mojmap/` の分は 1.20.1・1.21.1 の両方のビルドで流れる）が、自分の版の `ServerConfig`・`ClientConfig` と集合として一致するかを確かめる。翻訳の確かめは 1.12.2 の `LangFilesTest` だけなので、名前が揃っていれば全部の版の分を見たことになる（1.20.1・1.21.1・26.3 の設定のクラスはローダーに依存しないので、Minecraft なしで流せる）。設定を足す・消すときは、正本も直す。
- パッケージの直下（両側）: クライアントとサーバーが同じ条件（同期した設定）で判定するもの（`PlayerRules` だけは側ごとに見る値が違う。下）。対象の判定 `RightClickTargets`（成長・機械・収穫）・`AnimalTargets`・`VehicleTargets`・`MeleeTargets`、手 `HeldItems`、プレイヤー `PlayerRules`、使用時間と溜め `UseTimeCut`（`BowDraw`・`EatDraw`）・`HeldCharge`（`MeleeCharge`・`ThrowCharge`）、落下の見込み `FallDamage`、ガイドの本 `GuideBook`、的 `ItemTarget`、非公開のメンバー `Reflect`。
- `PlayerRules.canUse`: 弱点が出るのはサバイバルとクリエイティブだけ（アドベンチャーと観戦では出さない。的当ては別の仕組みなので遊べる）。サーバーはゲームモードを、クライアントは `allowEdit`（1.12.2）/ `mayBuild`（1.20.1・1.21.1）を見る。この値は通信されずクライアントが自分のゲームモードから決めるので、両側でこの値を見ると、サーバーの Mod が値を変えたときに「出るのに効かない」食い違いが起きる。
- `mojmap/` の約束（26.3 は下の `mojmap26/` を重ねて読む）: Minecraft のクラスを使ってよい（`common/` との違い）が、1.20.1（Forge・JDK 17）と 1.21.1（NeoForge・JDK 21）のどちらでもそのままビルドが通るものだけを置く（Java の書き方は 17 まで）。版ごとに違いが要るようになったら、そのファイルを両方の版のディレクトリに戻してそれぞれ直す（`mojmap/` の中で版を分ける仕組みは作らない）。名前で探すリフレクションを置くときは、SRG 名と Mojang の名前の両方を見る（1.20.1 は動いているとき SRG 名）。機能を足す・直すときは、まず `mojmap/` にあるかを見る（あれば 1 回の変更で 2 版に効く）。1.12.2 は名前も API も違うので、いつも自分のディレクトリ。
- `client/`: 弱点の状態・ヒット判定・描画・音・クライアント側のブースト。
- `server/`（論理サーバー）: ヒットの検証と効果・統計・節目・順位。
- `network/`: パケット（下の「通信」）。
- `config/`: 設定（下の「設定」）と、送る設定 `SyncedSettings`。

### ブロックの弱点の当たりと置き場所

- 採掘・成長・機械・収穫の弱点（`client/WeakSpot` のエンティティでないもの）は、外枠の箱（1.12.2 の `getSelectedBoundingBox`、1.20.1・1.21.1 の `getShape(...).bounds()`）の面に描き、当たりと面も、実際に当たった点・面ではなく、外枠の箱と照準の線（目から視線の向き）で決める（`ClientWeakSpotHandler.blockAim`・`common/FaceMath.rayEntryFace` / `rayPlane`）。凹凸のあるブロック（Mekanism の機械など）では、照準のわずかな動きで当たる面が変わり、採掘の弱点が出し直されて飛び回り、右クリックの弱点は面が合わず外れるため。線が箱に入らない（目が箱の中など）ときは、バニラの照準の面と点に戻す。ブロックへの照準そのもの（バニラがそのブロックを指しているか）は見るので、隣のブロックを狙って当たることはない。サーバーは面・点を見ていないので、クライアントだけの変更で済む。
- 置く・移る場所は、面の真正面の隣のブロックの形を面に写した長方形を避ける（`common/WeakSpotPlacer.place` の `blocked`。1.20.1・1.21.1 は `getShape(...).toAabbs()`、1.12.2 は当たり判定の箱、なければ選択の枠。パイプの本体と腕を別々に避けるため、箱ごとに分ける）。パイプの後ろの弱点は、バニラの照準が手前のパイプを指すので当てられないため。パイプ越しでも当たりにはしない（採掘ではパイプを掘ってしまい、右クリックはパイプへ行く。サーバーの検証も変える必要がある）。空気・1 マスの立方体（面が見えない）は避けない。全部の候補が重なるときは、避けずに置く。ほかのプレイヤーから届いたマークは、届いた位置のまま描く。

### 右クリックの弱点（成長・機械・収穫）

- 対象の判定は `RightClickTargets.classify`（機械 → 成長 → 収穫 → 自動の成長の順）。成長は `IGrowable` の `canGrow` と、追加リスト `growthExtraBlocks`（`common/BlockFilter` / `GrowthFilters`。状態の条件はプロパティの名前と値の名前で見るので、IC2 などのクラスに依存しない）。柱の植物（`COLUMN_BLOCKS`）はバニラの `updateTick` と同じ条件をコードで見る。機械は `ITickable` の TE と、予約された tick で動くレッドストーンの部品（`isScheduledMachine`）。
- 自動の成長（`isAutoGrowable`）: `getTickRandomly()` のブロックを、しゃがんでいるときだけ（Random Things の Time in a Bottle と同じ考え方。通常の右クリックを横取りしないため）。追加リストのブロックと `IGrowable` は自動の対象にしない（書いた条件を満たさないとき・育ちきったときに、拾い直さないため）。`randomTickSpeed` が 0 以下なら効果をかけない（IC2 の `BlockFoam.randomTick` がそのとき例外を投げる）。
- 対象を右クリックしたら、`RightClickBlock` をメインハンドで SUCCESS にしてキャンセルし、通常動作（GUI・オフハンドの設置）を止める。クライアントでキャンセルしてもバニラは右クリックのパケットを送るので、サーバーでも発火し、そこで「直前に右クリックした」ことを記録する。押しっぱなしでバニラは 4 tick ごとに右クリックする。
- 検証と効果は `server/RightClickHits`（成長は `randomTick` を余分に呼ぶ。キノコは `randomTick` では広がるだけなので、確率で `grow`）。育たないときの知らせは `server/GrowthWarnings`・`common/GrowthStuck`。収穫は `server/HarvestHits`・`common/HarvestBonus`（壊す前にローダーの壊すときのフック（1.12.2 `ForgeHooks.onBlockBreakEvent`・1.20.1 `ForgeHooks.onBlockBreakEvent`・1.21.1 / 26.3 `CommonHooks.fireBlockBreak`）を通し、アドベンチャーモードと保護 Mod の中止を確かめる）。
- 機械の加速は `server/MachineAccelerator`（Time in a Bottle と同じく `update()` を余分に呼ぶ。例外はあえて捕まえない: クラッシュレポートで機械を特定し、`excludedBlocks` に足してもらう。ユーザーの判断）。レッドストーンの部品は `server/ScheduledTicks`・`common/ScheduledBoost`（予約の前倒し。`getPendingBlockUpdates` は X と Z だけで絞るので、同じ列のほかの予約は元の時刻のまま入れ直す。ディスペンサーの余分の発射は非公開の `dispense`）。
- 「手が空いている」は、空か右クリックで何もしないアイテム（`HeldItems.isFree`。クラスが右クリックの 4 つのメソッドを上書きしていないか）。動物では、さらにバニラの動物の側が反応する物（`isBreedingItem`・オオカミの骨・馬の小麦と砂糖）を外す。右クリックで動くアイテムは版ごとに違う（1.13 から斧で皮をはぐ、1.14 から鉄でゴーレムを直す、など）。

### 採掘

- 対象: 壊せて、今の破壊速度で 1 tick に進む量（`getPlayerRelativeBlockHardness`）が 1.0 未満のブロック。1.0 以上はバニラの `PlayerControllerMP.clickBlock` がクリックした瞬間に壊し、「掘っている」状態にも入らない。このブロックは掘る前の弱点だけを出し、掘る前に当てていれば、統計の「壊したブロック数」と耐久回復に数える（予約の確定は `LeftClickBlock` で、バニラが壊すより先）。
- クライアント: `ClientWeakSpotHandler`（照準と出し直し）・`MiningBoost`（ブースト・掘る前のヒット・次を掘るまでの待ち）・`WeakSpotRenderer`。サーバー: `ServerBoostTracker`（下の「重要」の節）・`MiningRewards`（耐久回復と節目）。
- 掘る前のヒット: 照準のブロックに薄く出し、左クリックを押している間だけ当たる（照準を合わせるだけで当たると、ブロックを交互に見るだけでコンボが増え続けるため）。サーバーは予約にして、掘り始めた瞬間に確定する（`ServerBoostTracker.RESERVED`。掘らずにコンボを稼げないように）。
- 次を掘るまでの待ち: 当てたブロックを壊したら、`PlayerControllerMP` の非公開の `blockHitDelay`（バニラは 5）を 0 にする。サーバーはこの待ちを確かめていない。
- 耐久回復はブロックを壊したときに精算する（`common/RepairSettlement`）。`BreakEvent` はツールの耐久が減る前に来るので、耐久が残り 1 でもツールが残る。
- 耐久バー（`common/BlockHealthBar`）の進み具合は、`client/MiningProgress` が `PlayerControllerMP` の非公開のフィールドを読む。

### 照準のまわり・画面の上の弱点

- 照準のまわり（乗り物・食事・弓・はしご・走り・エリトラ・投げる物・近接・ゲート・泳ぎ・落下）: 土台は `AimSpotKind` / `AimSpots`、描き方と当たり判定は `HudSpot`・`ScreenProjection`・`FishingMath.allowedAngle`、向きの計算は `common/BowMath`。種類ごとのクラスは条件・出し方・効果・ゲージだけを書く。
  - 動いている間に出す種類（走り・はしご・泳ぎ・エリトラ・乗り物）は、条件が一瞬外れても 10 tick 残す（サーバーの `MoveHits` の「直前 10 tick」と同じ。バニラは壁にこすれた瞬間に走りを一度切るので、2 マスの通路で弱点がちらついていた）。残している間は当たらない（走っていないときの加速を防ぐため）。遊び方として弱点を止めるとき（`allowed` が外れる。一時オフ・種類のオフなど）は、残さずにすぐ消す。
  - 近接は左右だけ（走りの上下と見分けるため）。pitch は ±60 度で止め、yaw のずれを 1 / cos で広げる（真上・真下では yaw をずらしても照準の中央になり、当て放題だった）。
  - 照準が水平から大きく上下を向いていたら、水平に戻る側に出す（当て続けても真上・真下まで行かないように）。
  - 移動の加速: はしご・泳ぎ・ボートはクライアントが `move` で足す（泳ぎは 1.12.2 の移動速度の値が水中に効かないため、ボートは乗っている人のクライアントが動きを決めるため）。ボートの足す分に上限は付けない（マルチプレイで 1 tick 10 ブロックを超えると、バニラのサーバーが元の位置に戻す。シングルプレイの持ち主には、その判定がない）。馬・豚・走りはサーバーの `server/SpeedModifier`。トロッコはサーバーで `onUpdate` を余分に呼ぶ（レールの最高速度は `BlockRailBase` が決めていて上げられないため）。
- 画面の上のマーカー（睡眠・エンチャント）: 土台は `ScreenSpotKind` / `ScreenSpots`。`DrawScreenEvent.Post` は、コンテナ画面（エンチャント台）ではアイテム用のライティングが有効のまま来るので、入口で切る（切らないと円と文字が暗くなる）。
- HUD の図形: `HudSpot.beginOverlay` / `endOverlay`（`ScreenProjection.fill` の頂点の並びが、GUI では裏向きの面になるため）。
- 釣り（`client/FishingSpot`・`server/FishingHits`）: 浮きの待ち時間は非公開のフィールド（`ticksCaughtDelay` など）。浮きのブロックが水で液体の高さ > 0 のときだけ待っているとみなす（浮きは一度水に入ると `BOBBING` のまま戻らないので、縁に引っかかると、減らしても魚が来ない）。この判定は `FishingWater.isFloating` で、クライアントが弱点を出す条件にも同じものを使う（`isInWater()` は箱の下端と水面を比べるので、水源で浮きが揺れると約半分の tick が false になり、弱点がちらつく）。
- 弓（`BowSpot`・`BowHits`・`BowDraw`）: 残り時間は `LivingEntityUseItemEvent.Tick` の `setDuration` で減らす。放つときは Stop が ArrowLoose より先に来るので、Stop では消さない。過剰チャージは `ArrowLooseEvent` で倍率を覚え、同じ tick の `EntityJoinWorldEvent` の矢に掛ける。
- 近接（`MeleeSpot`・`MeleeHits`・`MeleeCharge`）: 溜めを使う攻撃はクリティカルにしない（バニラの剣の薙ぎ払いは「クリティカルでない」ことが条件のため）。代わりに、その tick の同じプレイヤーのダメージ（正面と薙ぎ払いの周り）に `LivingHurtEvent` で倍率を掛ける。
- 投げる物（`ThrowSpot`・`ThrowHits`）: 溜めは `RightClickItem` で使い、同じ tick の `EntityJoinWorldEvent` の `EntityThrowable` の `motion` に掛ける（追跡の前なので見た目も同じ）。
- ゲート（`PortalSpot`・`PortalHits`）: 非公開の `portalCounter` を進める。エンチャント（`EnchantSpot`・`EnchantHits`）: 非公開の `xpSeed` を新しい乱数にして候補を引き直す。睡眠（`SleepSpot`・`SleepHits`）: `setWorldTime` で進め、すぐに `SPacketTimeUpdate` を送る。ゲートとエンチャントは、読めなければ `SyncedSettings` のその種類のオンを false で送る。
- エリトラ（`ElytraSpot`・`MoveHits`）: 当てた瞬間に `motion` を足す（上限なし。ユーザーの方針）。マルチでは、バニラのサーバー（`NetHandlerPlayServer#processPlayer`）が、1 tick の移動の距離の 2 乗が 100（エリトラで飛んでいる間は 300）を超えると元の位置に引き戻す（ログに `moved too quickly!`）。`/gamerule disableElytraMovementCheck true` を案内している（`doc/play.md`・`doc/install.md`）。
- 落下（`FallSpot`・`MoveHits`・`common/FallMath`・`FallDamage`）: 着地のダメージはサーバーが `fallDistance` から決めるので、当てたら両側で `fallDistance` を減らす（負にして着地まで持ち越す）。見込みのダメージはバニラの `EntityLivingBase#fall` と `applyPotionDamageCalculations` と同じ式（落下は防具の防御値では減らず、保護のエンチャントは効く）。真下の地面は 1 ブロックずつ調べる（形のないブロックを飛ばして探すと、水も素通りしていた）。進捗「九死に一生」は、着地から 10 tick 生きていたら与える（`MoveHits.State.closeCall`）。
- `server/MoveHits`（はしご・エリトラ・走り・泳ぎ・落下）: サーバーの位置は遅れて届くので、直前 10 tick のどこかで条件を満たしていたかで確かめる。

### 動物

- 判定は両側の `AnimalTargets`。動物のタイマーはクライアントに届いていない（`getGrowingAge` は ±1、卵のタイマー・村人の取引は同期されない）ので、`AnimalStates` が問い合わせ（`QueryMessage` / `StateMessage`）、返事が来るまで弱点を出さない。バニラの動作の抑止は、サーバーは自分で調べて止め、クライアントは返事を覚えているときだけ止める（最初の右クリックは返事の前なので、サーバーが止める）。
- 効果は `server/AnimalHits`（子供が大人になるヒットでは年齢を 0 にし、餌で進めた分の待ちを残さずすぐ繁殖できるようにする。1.12.2 はバニラの `ageUp` のあとに `setGrowingAge(0)`）。村人の取引は `server/VillagerTrades`（非公開の `buyingList`・`populateBuyingList`）。繁殖できない理由は `server/VillagerBreedHints`（理由をつないだ 1 つの文をアクションバー向けに送る）・`common/VillagerBreeding`（バニラの `EntityAIVillagerMate` と同じ条件。`getIsWillingToMate(true)` は食べ物を減らすので `false` で読む。バニラの `hasEnoughFoodToBreed` はビートルートも数えるが、その気にするときに減らさないので、その気にならない）。アクションバーは折り返さず長い文がはみ出すので、クライアントの `client/BreedHintHud` がチャット受信イベントで `weakspot.breed.line` / `.ready` のアクションバー向けの文だけを取り消し、理由ごとに分けて体力バーの上に描く（行の位置はローダーの HUD の積み上がり高さ `left_height` / `leftHeight` から。形が読めなければ取り消さず、アクションバーにそのまま出る）。表示は右クリックを押して、受け取ったときと同じ村人を見ている間と、照準を外すかキーを離してから 100 tick（読み終える前に消えないように）。見ている間に最後に受け取ってから 60 tick 来なければ消す。長押しで別の村人に合わせたとき（その村人の返事が来るまで出さない）・画面が開いたとき・使えない人になったときはすぐ消す。何も見ていないときに届いた返事は、直前の村人への遅れた返事として扱う。既知の制限: 文に村人の id が入っていないので、照準を村人から村人へ素早く移すと、遅れて届いた前の村人の理由が最大約 1 秒出ることがある（直さない。ユーザーの判断）。サーバーは同じ文の重複を止めない（送る回数は `RequestLimit.VILLAGER` が抑える）。しゃがみ＋素手の村人への右クリックは、タイマーがなくても取引画面を開かせない（`AnimalTargets.cancelIfWeakSpotApplies`）。
- 自分の動物の弱点は、体に隠れた部分も深度テストを切って薄く重ねる（ニワトリなど、模型が当たり判定の箱より外に出るため）。

### 表示と音（クライアント）

- 描画: ブロック・生き物の弱点は `WeakSpotRenderer`（目との間に水・溶岩があれば深度テストを切る。1.12.2 では水面も深度を書くので、水の中のブロックの弱点が隠れていた。照準の先のブロックは液体のほかにさえぎる物がないので、壁が透けることはない）。配置は `common/WeakSpotPlacer`、動きと残像は `common/MarkerMotion`（表示位置と当たり判定の位置は別）。バーは `WorldBar`（`GrowthBar`・`AnimalBar`・`MachineBars`）と `OwnSpotBars`。
- 音: `HitSounds`（音の高さは `common/HitStreak` の連続ヒット数から `HitPitch` / `HitScale`）。和音は旋律より下に重ねる（ピッチの上限 2.0 のため）。プリセットは `config/SoundPreset`、画面は `SoundTab`・`MyPresetsScreen`（バニラのボタンは右クリックを拾わないので、`SoundTab.mouseClicked` で受ける）。
- コンボの表示: `ComboHud`（段階は `common/ComboTier`・`ComboMilestones`・`ComboFactor`）、節目の演出は `ComboEffects`・`MilestoneEffects`（累計の節目のタイトルを優先する）。
- 自分の弱点の見た目と種類のオン・オフ: `MarkerLook`・`KindSwitches`・`common/KindMask`。オフの種類は `SwitchMessage` でサーバーにも送り、右クリックの抑止とヒットの受け付けを止める（バニラの動きに戻すため）。
- 一時オフ（`ToggleKeyHandler`。HOME キー。J は JourneyMap と重なるため）: まとめて止めるのは `ClientWeakSpotHandler.stopOwnWeakSpots`。サーバーにも `SwitchMessage` で伝え、`ServerSwitches` が右クリックの抑止・ヒット・ブースト・マークの転送を止める。
- 他のプレイヤー: マークは `OtherMarkers` → `MarkerRelay`（サーバーは検証せずに転送する）、音は `OtherHitMessage`、頭の上のコンボは `OtherCombos`、節目の知らせの非表示は `OthersMilestoneFilter`。
- 統計画面（K キー）: `StatsScreen` と各タブ（`StatsTab`・`SoundTab`・`KindsTab`・`TargetTab`。土台 `StatsScreenTab`）。設定画面は `WeakSpotGuiFactory` が `common/SettingGroups` のまとめで組む（ファイルのカテゴリではなく、種類・用途で）。
- 更新のお知らせ `UpdateNotes`（`weakspot.news.<版>`）と、新しい版の通知 `UpdateCheckNotice`（Forge の `updateJSON`。`main` の `update.json`）。`/weakspot bug` は `BugCommand`・`common/BugReport`（`ClientCommandHandler` で受ける。サーバーの `/weakspot` は OP 権限が要り、ソロでチートがオフだと打てないため。古い Java は Windows 10・11 を「Windows 8.1」と答えるので注記する）。リンクは `OPEN_URL` ではなく `RUN_COMMAND` の `/weakspot bug open` で、URL を作り直して直接開く（バニラの確認画面は URL を全文表示し、長いとボタンが画面の外に出る。URL はチャットの長さの上限に当たるので引数で渡さない）。この開き方はバニラの「チャットのリンク」「リンクを開く前に確認」の設定を通らないが、行き先は固定の GitHub なので、そのままにする。Mod の一覧は URL に入れず、クリップボードから貼ってもらう（URL の長さを Mod の数に依らず一定にするため。GitHub にログインしていないと、戻り先としてもう一度符号化されて伸びる）。Windows・macOS 以外では、バニラの開き方（失敗に気付けず、xdg-open の出力の受け口をすぐ閉じる）を使わず、`LinuxBrowser` が `BugReport.openCommands` を順に別のスレッドで試す（3 秒で終わらなければ開けたとみなす）。クリック後には、ゲームの後ろで開いて気付かない場合に備え、雛形だけの短いリンク `BugReport.PLAIN_FORM_URL` をいつも出す。
- 版の違い: 接続できるのは同じマイナー同士（1.12.2 は `acceptableRemoteVersions`、1.20.1・1.21.1 は `Network.PROTOCOL`）。サーバーとクライアントの両方が要る機能、サーバーから送る文の新しい翻訳キー、メッセージの種類や送り先の追加はマイナーで足すので、同じマイナーの中で版を確かめて機能を切り替える仕組みは持たない。パッチの違いは知らせない（クライアントが申告する版の文字列は確かめようがないため。新しい版は、クライアントの更新の知らせ `UpdateCheckNotice` で分かる）。サーバーの版は `SyncedSettings.serverVersion` で届き、`/weakspot bug` の環境の欄に書く。

### 的当て・記録・知らせ（サーバー）

- 的当て: `ItemTarget`・`server/TargetRounds`・`client/TargetPlay`・`common/TargetRules`。ラウンドの時間はサーバーの tick で数える。弱点の大きさの設定 `spotSize` は掛けない（記録を公平にするため）。的の位置はクライアントが、始めたときの向きからのずれで持つ。記録は `MiningStats` の `targetBest`・`targetRounds`（「統計をリセット」では消さない。ご褒美の解放が消えるため）。ご褒美の段階は、自己ベストと取った進捗の高いほう（`TargetRules.Tier.unlocked`。しきい値を上げる前に取った段階を残すため）。
- 統計: `ServerStats`（累計はプレイヤーの永続データ `PlayerPersisted` の `weakspot`、「今回」はメモリ）、`common/MiningStats`（保存の形の正本は `save` / `load`。NBT を `MiningStats.Store` に包んで渡すのは、1.12.2 は `ServerStats`、1.20.1・1.21.1 は `mojmap/` の `server/StatsNbt`（NBT の API の形が同じ版で共有する。置き場所＝どのタグに入れるかは版ごとの `ServerStats`）。キーは `saveKey`。キーの名前と型を変えると古いワールドが読めなくなる）。節目は `MiningRewards`・`common/Milestones`。進捗は `WeakSpotAdvancements`（条件はどれも `minecraft:impossible` で、サーバーが与える。ログインで累計から判定し直す）。順位は `Leaderboard`（ワールドの保存データ `data/weakspot_leaderboard.dat`。同じ数は名前の順）。
- 配る物: `GuideBookGiver`（ガイドの本・的・ようこその案内。永続データの `guideGiven`・`targetsGiven`・`targetGiftVersion`（ない人は 1.11.0 とみなす））。
- ほかのプレイヤーへの知らせ: 節目・コンボの段階・的当ての 1 位（`MiningRewards.broadcast*`・`TargetRounds`）。
- サーバーからの文: 翻訳キーで送り、クライアントが自分の言語で文にする（新しいキーはマイナーで足すので、相手のクライアントは必ずキーを持っている）。翻訳の値は `%s`／`%1$s` の形だけ（クライアントの翻訳がこの形しか扱えない。`LangFilesTest` が確かめる）。
- コマンド: `WeakSpotCommand`（`stats` / `reset` は権限 2、`top` はだれでも、`reload` は `WeakSpotConfig.reloadFromFile`）。引数なしの説明（1.12.2 は `/help` も）は、OP でなければ `top` と `bug` だけ（`weakspot.command.usage.everyone`）。`reset`・`reload` の結果は、バニラの管理コマンドと同じくほかのオペレーターにも知らせる。1.12.2 は `checkPermission` をいつも通し（既定の判定は、必要なレベルが 0 でも非 OP を弾く）、OP かは `execute` で確かめる。

### 共通の部品

`mc1.12.2/src/test/.../compat/WireCompatTest` が、統計・設定の送る中身と保存のキーがパッチの間に 1 バイトも変わらないことを確かめる（通信・保存の形を変えるマイナーでは、期待値を作り直す）。

- ヒットの受け付け: `server/HitHandlers`（種類 → 処理の表。`HitHandlersTest` が全種類の登録を確かめる）→ `server/HitGate`（`allowed` / `ready` / `mark` / `take` / `accept`、クライアントからの要求の頻度は `request`。間隔は `common/HitBudget`。受け付けたあとの統計・節目・コンボ・ほかの人への音は `accept` にまとめる）。
- クライアントから来た座標・生き物: `server/Reach`（`block` は読み込み済みか → 届く距離の属性 + 16、`entity` は属性 + 16。版ごとに API が違うので各版にある）。座標を読む入口（採掘の掘り始め・採掘のヒット・右クリック・機械の問い合わせ）と動物のヒット・問い合わせは、どれもこれを通してから読む。理由は「クライアントを信じる範囲」。
- 生き物をキーにした表: Guava の `new MapMaker().weakKeys().makeMap()`（同じオブジェクトかで比べ、弱いキーで持つ）。`WeakHashMap` は `Entity.equals`（entity id の比較）で比べるので、シングルプレイ・LAN のホストでは、クライアント側とサーバー側のプレイヤーが同じエントリを共有してしまう（溜めのように両側で同じ表を使うもの）。リスポーンで作り直されたプレイヤーも同じ id なので、古いエントリを引き継いでしまう。`resources/EntityMapsTest` が main のソースの `WeakHashMap` を見つける。
- 後片付け: `HitGate.forgetAll`（ログアウト・リスポーン・ディメンション移動。プレイヤーごとの記憶を持つクラスはここに並ぶ）。
- 種類の表: `HitKind`（初期の色・コンボの掛け数を使うか）、`SyncedSettings.enabled(kind)` / `minHitInterval(kind)`（フィールドの名前の規則 `<key>WeakSpotEnabled` / `<key>MinHitIntervalTicks` で表を作る）、`SyncedSettings.server()`（サーバーの自分の設定。`fromConfig()` はリフレクションで約 80 項目を集めるので、ヒットのたびに呼ばない）。
- コンボ: `common/ComboFactor`（掛け数）、`ServerStats.countStreak`、本人のコンボの直し `server/ComboRelay.checkOwn`・`common/ComboSync`。
- 照準のまわり・画面の上: `AimSpotKind` / `AimSpots`、`ScreenSpotKind` / `ScreenSpots`（置き場所の選び方は `placeRandom`）、`HudSpot.gauge`・`ChargeGauge`、`ScreenProjection.drawMarker` / `edgeArrow`、`common/TimedBoost`・`common/TimedBoostMath`。
- そのほか: `UseTimeCut`、`server/SpeedModifier`、`common/QueryThrottle`、`server/QueryHandlers`（状態を問い合わせる種類を足すときは、表に足す。パケットは足さない）、`Reflect` / `Reflect.lazyField`（名前の試し方は [development.md](development.md) の「開発環境の細かいこと」）、`network/ServerThread.run`（もう名簿にいない＝切断の処理が済んだ人のパケットは捨てる。切断のあとに動くと、`HitGate.forgetAll` で片付けた記憶を作り直すため。3 つの版）。
- **弱点の種類を足すときに直す所**（1.20.1・1.21.1 は、`mojmap/` にあるクラスなら 1 か所。同じファイルが `mojmap26/` にもあればそちらも）: `HitKind`（末尾に）、`server/HitHandlers` とその種類の `*Hits`、照準のまわりなら `AimSpotKind` を継いだクラスと `AimSpots.KINDS`、画面の上なら `ScreenSpotKind` を継いだクラスと `ScreenSpots.KINDS`、統計（`MiningStats` の配列と保存 `save` / `load` は自動。送る並びに入るので通信が変わる → マイナー）、`SyncedSettings` のフィールドと `WIRE`・`WeakSpotConfig`（同じ名前。名前の規則に合わせると種類の表に自動で入る。上の「種類の表」）、プレイヤーごとの記憶を持つなら `HitGate.forgetAll`、`KindMask`・「弱点マーカー」タブ、lang（統計・設定の説明・節目）、`README.md` の種類の一覧・`README.en.md` の種類の名前・`doc/store/description.md` の種類の表・`doc/play.md`・`doc/config.md`・この文書、ガイドの本（`GuideBook.CONTENT`）。

### 通信

`network/`（1.12.2 は `WeakSpotMod.preInit` で登録し、番号は登録順。1.21.1 は `Network.register` で、ID は `weakspot:<名前>`。1.20.1 は `Network.register` で `SimpleChannel`（`weakspot:main`）に登録し、番号は登録順。中身の並びはどの版でも同じ）。

| 番号 | メッセージ | 向き | 中身 |
|---|---|---|---|
| 0 | `HitMessage` | C→S | ヒット（種類・位置・連続ヒット数・エンティティ ID） |
| 1 | `OtherHitMessage` | S→C | 受け付けたヒットを近くのプレイヤーへ（音。的当ての ✕ は `miss`） |
| 2 | `SettingsMessage` | S→C | `SyncedSettings`（並びは `SyncedSettings.WIRE`） |
| 3 / 4 | `StatsRequestMessage` / `StatsMessage` | C→S / S→C | 統計の要求（リセットを含む）と統計（最後に的当ての上位） |
| 5 | `MilestoneMessage` | S→C | 節目 |
| 6 / 7 | `MarkerMessage` / `OtherMarkerMessage` | C→S / S→C | 弱点のマーク |
| 8 | `SwitchMessage` | C→S | 一時オフ・機械の粒子・オフの種類のビット |
| 9 / 10 | `QueryMessage` / `StateMessage` | C→S / S→C | 状態の問い合わせと返事（動物・釣り・機械） |
| 11 | `OtherComboMessage` | S→C | 頭の上のコンボと、本人のコンボの直し |
| 12 / 13 | `TargetMessage` / `TargetActionMessage` | S→C / C→S | 的当て |
| 14 | `OtherTargetMessage` | S→C | 近くのプレイヤーの的当てのヒット数 |

## クライアントを信じる範囲

不正対策の方針（ユーザーの判断）。

- **サーバーが正**: コンボの数（掛け数・節目・告知・進捗）、統計、間隔、種類ごとの条件、的当ての時間。クライアントから来た数（`HitMessage` の `streak` など）は、ほかの人の音の高さと、ずれの確認（`ComboRelay.checkOwn`）にしか使わず、サーバーの数をそれに合わせない。
- **クライアントを信じている所**: 「照準が弱点に合った」こと（全種類）。改造クライアントなら、合わせずに当てたと送れる。ただし間隔と条件はサーバーが確かめるので（間隔は 4 回分まで貯められる `HitBudget`）、得られるのは普通に当て続けたときと同じまで（最初の 4 回分を一度に使える程度）で、バニラ用のチートツールでもできる程度。**塞がない**。
- **的当て**: 当てた・✕ もクライアントの申告なので、ハズレを無視して記録・順位・告知を荒らせる。対策（弱点の位置をサーバーが決めて向きを確かめる。[roadmap.md](roadmap.md) の案 A）は、公開サーバーで遊ぶ予定が出るまで保留。
- **座標と届く距離**: 読み込まれていない座標を読むと、サーバーはチャンクを同期で読み込み、無ければ生成する。なので、クライアントから来た座標は、ブロックを読む前に読み込み済みかを確かめる（`server/Reach`）。採掘の掘り始めのイベント（`LeftClickBlock`）は、Forge 1.20.1・NeoForge 1.21.1 ではバニラの距離の確認より前に来るので、ここでも確かめる（1.12.2 は Forge が距離を確かめてから出す）。距離は届く距離の属性 + 16 ブロックで、大きく外れていないかを見るだけ（守りは読み込みの確認が受け持つ。属性で範囲を伸ばす Mod にはそのまま付いていき、属性を使わない Mod も 16 ブロックまでは受け付ける）。ブロックでは遠くに当てても得はない（採掘のヒットは掘っているブロックと同じ座標でしか確定せず、右クリックの系統はバニラが受け付けた右クリックの座標と同じでないと通らない）。動物のヒットと問い合わせはバニラの操作に結び付いていないので、改造クライアントなら属性 + 16（初期値で 19〜21 ブロック）先の動物に壁越しでも効かせられるが、間隔は守られるので、得られるのはふつうに当て続けたときと同じまで。**塞がない**。
- サーバーからクライアントへ送るものは間引く（1 人あたりの送信の間隔を決める）。でたらめな通知を大量に送られても、サーバーの送信が増えないように。
- **要求の頻度**: 統計の要求（リセットを含む）・村人の繁殖の案内・状態の問い合わせ（`QueryMessage`）は、プレイヤーごとの `HitBudget`（4 回分まで貯められる）で間引き、通らなければ返事をせずに捨てる（`HitGate.request`。統計・村人は 20 tick、問い合わせは 1 tick ごとに 1 回分。ログアウトで消す）。使えない人（`PlayerRules.canUse`。アドベンチャー・観戦）の問い合わせには答えない。統計は落とすと画面が空欄のままになり（クライアントは画面を開いたときだけ送る）、問い合わせは命中時に間隔を待たずに送るので、これより厳しくしない。

## 重要: サーバー側のブーストは時間枠ではない

1.12.2 のサーバー（`PlayerInteractionManager#blockRemoving`）は進捗を積算せず、破壊完了の通知を受けた瞬間に「**現在の**破壊速度 × (経過tick+1) ≥ 0.7」で判定する。そのため、サーバー側でも時間枠の間だけ倍率を掛けると、判定の瞬間が枠外のときにブーストが効かない。そうなるとブロックが戻り、後から通常速度で壊れる。
そこでサーバーは、ヒットごとに追加進捗 `(倍率-1)×継続tick×コンボの掛け数`（`BoostMath.extraTicksPerHit`）を貯め、そのブロックの `BreakSpeed` に `1 + 追加tick/(経過tick+1)` を掛ける（`BoostMath`）。こうすると積算した場合と同じ結果になる。

- ヒット間隔の制限は、クライアントが `minHitIntervalTicks`（成長・機械はそれぞれの設定）、サーバーは `HitBudget`。サーバーがヒットを拒否してクライアントだけブーストされると、ブロックが一度戻って見える。
- 採掘のコンボ倍率: クライアントは時間枠の中の速さに `BoostMath.clientMultiplier` を掛ける（掛け数は自分のコンボ数から）。サーバーは `HitGate.accept` が返すコンボ数から。境目で一瞬ずれても、サーバーは進み具合 70% で壊れたことを認めるので吸収される。

### 見えない壁（ゴーストブロック）の対策（issue #38）

バニラ（`NetHandlerPlayServer.processPlayerDigging`）は、掘り終わり（STOP）と中断（ABORT）のあとはブロックが空気でなければ `SPacketBlockChange` を返すが、**掘り始め（START）には返さない**。クライアントの `PlayerControllerMP.clickBlock` は START を送ってから「1 tick で壊れるか」を判定し、壊れるならその場で壊す（STOP は送らない）。そのため、クライアントのブーストがクリックし直しても続くと、サーバーで戻ったブロックをクリックし直したとき、クライアントだけでその場で壊れ、サーバーには残る。対策は 3 つ:

- クリックのたびにブーストを捨てる（`MiningBoost.onLeftClickBlock`・`ServerBoostTracker`。`LeftClickBlock` は、その場で壊れるかの判定より先に来る。例外: 掘る前のヒットと、待ちを 0 にするための当てたブロックは残す）。
- サーバーは、クリックした座標と前の座標の今の状態を、その tick の終わりに本人にだけ `SPacketBlockChange` で送り直す（`ServerBoostTracker.queueResend`）。古いクライアントや、ほかの Mod で速さがずれたときも、同じ tick のうちに戻る。
- 保留の破壊: バニラの `blockRemoving` は、進捗が 0.7 未満で掘り終わりが届くと破壊を保留にする（`receivedFinishDiggingPacket` / `delayedDestroyPos`）。**保留は 1 枠だけ**で、埋まっていると次の不足は捨てられて STOP の返事でブロックが戻る。保留中のブロックは「今の速さ × 経過 tick ≥ 1.0」で壊れる。違うブロックを掘り始めても、保留中のブロックには追加進捗を掛け続ける（`ServerBoostTracker.DELAYED`）。保留のあとに壊れたら、統計・耐久回復に数える。

## 1.20.1 版・1.21.1 版・26.3 版

共通の考え方（上の各節）は同じで、Minecraft・ローダーの API で違う所だけを書く。1.20.1 版は 1.21.1 版を手本に移したもの。下の各項目は 1.21.1 版のことで、1.20.1 版も同じ（違う所だけを、「1.20.1 版で違う所」「26.3 版で違う所」に書く）。

- 入口: `WeakSpotMod`（`@Mod`。設定・通信・登録・サーバーのイベント）。物理クライアントでは `client.ClientProxy` を名前で作る（専用サーバーでクライアントのクラスを読まないため。1.12.2 の `@SidedProxy` と同じ考え）。アイテムと保存データの登録は `Registration`。
- 非公開のメンバーは `accesstransformer.cfg`（1.12.2 の `Reflect` に当たる）。読めないときの代わりの動き（1.12.2 の「読めなければ弱点を出さない」）は要らないので、`EnchantHits`・`PortalHits` の `isAvailable` はいつも true。
- 毎フレームのヒット判定と、ワールドへの描画: `RenderLevelStageEvent` の `AFTER_WEATHER`（モデルビューにカメラの向きが入っている最後の段）。頂点はカメラ（目）からの相対座標。HUD の弱点の投影に使う行列も、ここで `ScreenProjection.onFrame` に渡す。
- HUD は `RenderGuiEvent.Post`、GUI の上は `ScreenEvent.Render.Post`。色だけの図形は `client/Draw`（1.21 には `GL_LINE_LOOP` がないので、線の輪は最初の点に戻して閉じる）。
- 採掘: クライアントの `MultiPlayerGameMode` とサーバーの `ServerPlayerGameMode` の判定（積算／「破壊速度 × (経過tick+1) ≥ 0.7」・保留 1 枠）は 1.12.2 と同じなので、`BoostMath` をそのまま使う。NeoForge は `LeftClickBlock` を、クライアントでは押している間毎 tick（`CLIENT_HOLD`）、サーバーでは掘り終わり・中断でも送るので、ブーストを捨てるのは `START` だけ。サーバーが状態を送り直すのは `ClientboundBlockUpdatePacket`。
- 機械: かまどなどの ticker はサーバーにしかないので、毎 tick 動くブロックの一覧はサーバーが作って `SyncedSettings.tickingBlocks` で送る（1.20.1・1.21.1 版の項目）。加速は ticker を余分に呼ぶ。レッドストーン部品の予約は、チャンクの `LevelChunkTicks` から探して早め、同じ位置・ブロックの予約を消してから入れ直す（予約は 1 つまでのため）。クラフターは ticker も持つが（作る見た目の動きだけ）、ディスペンサーと同じ「1 回の信号で複数回」の部品として扱う（`RightClickTargets.isBurstMachine`。2 回目からは予約の処理 `state.tick` を呼ぶ）。
- 弓（`BowDraw`）: トライデント・クロスボウも同じ弱点。引き切りの tick は `BowDraw.fullTicks`（クロスボウは高速装填を含む）、1 ヒットの量は `BowMath.scaledHitTicks`（弓の `bowHitTicks` と同じ割合。端数は持ち越す）。どちらもバニラが離したときの残り時間で引きを決めるので、まだ減らしていない分は `LivingEntityUseItemEvent.Stop` で `useItemRemaining` に入れる。過剰チャージ: トライデントは出た `ThrownTrident`、クロスボウは撃った矢（`setBaseDamage`）・花火に掛ける。トライデント・花火は威力が baseDamage で決まらないので、persistent data に倍率を書いて `LivingIncomingDamageEvent` で掛ける。激流は、バニラが押すのと同じ向きに倍率の残りの分を両側で押す。クロスボウの過剰チャージは、装填したとき（Stop）にアイテムの `custom_data`（`weakspot_overcharge`）に書き（矢がなく装填できないときは書かない）、撃つ直前（`RightClickItem`）に読んで消す（持ち替えても残すため。バニラの欄なので、Mod を外しても読める）。
- 近接: メイスも対象（`MeleeCharge.isWeapon`）。落下の上乗せはバニラがクリティカルの倍率より先に足すので、溜めの倍率は落下の分にも掛かる。
- 動物: アルマジロのウロコは、ニワトリの卵と同じ間隔（6000〜11999 tick）なので、卵の設定と `AnimalTimers.eggAfterHit` を使い、`Timer.SCUTE` で別のバーにする。村人の繁殖の案内は、1.14 以降の条件（空いているベッド・食べ物の点数）で `VillagerBreeding.reasonsWithBeds`。取引の段階の解放は、職業レベルを 1 つ上げる。
- ネザーゲート: 待ちは `Entity.portalProcess`（`PortalProcessor.portalTime`）。ネザーゲートだけ（エンドのゲートは待たない）。
- 収穫: 1.21 には `HarvestDropsEvent` がないので、収穫物は `CommonHooks.handleBlockDrops`（`BlockDropsEvent`）を通す。壊すときの許可は `CommonHooks.fireBlockBreak`。
- 保存データ: プレイヤーはデータアタッチメント `Registration.PLAYER_DATA`（死んでも残す。中身のキーは 1.12.2 の `PlayerPersisted.weakspot` と同じ）、順位はワールドの `SavedData`（`weakspot_leaderboard`）。
- 設定: `ModConfigSpec` を、`ServerConfig`・`ClientConfig` のフィールドと注釈（`config/Config`）からリフレクションで組む（項目の名前・範囲・説明を 1.12.2 と 1 か所で揃えるため）。ファイルを保存すると NeoForge が読み直し（`ModConfigEvent.Reloading`）、サーバーの項目なら全員に送り直す。設定画面から保存したときは、この読み直しと保存のあとの 2 回送る（害はなく、ローダーの読み直しの知らせ方が変わっても送り漏れないように、重複は消さない）。読み直しでは、そのファイル（server／client）の値だけをフィールドへ写す（NeoForge は保存の中で読み直しを知らせるので、両方を写すと、設定画面で変えてまだ保存していないもう片方の値が元に戻る）。設定画面は `WeakSpotGuiFactory`（NeoForge の標準の画面はファイルのカテゴリの並びになるので、`SettingGroups` のまとめで自作。1.20.1 版も同じ）。まとめの一覧も項目の画面も、画面に入らないときはページに分ける（Forge 1.12.2 の画面と違ってスクロールしないので、GUI の大きさが大きいと下の段が「完了」と重なる）。説明はバニラの `Tooltip` で、本当の改行で行が分かれる。
- コマンド: サーバーの `/weakspot` は Brigadier。クライアントの `/weakspot bug`・`skipupdate` は `RegisterClientCommandsEvent`（クライアントに無いサブコマンドは、NeoForge がそのままサーバーへ送る）。

### 1.20.1 版で違う所

- ローダーは Forge 47（ForgeGradle 6）。動いているときの名前は **SRG 名**なので、`accesstransformer.cfg` は SRG 名で書き、名前で探すリフレクション（`HeldItems` の右クリックのメソッド）は Mojang の名前と SRG 名の両方を見る（1.21.1 は動いているときも Mojang の名前）。
- 通信: `SimpleChannel`（`Network.PROTOCOL` が同じ相手だけ。ハンドラーはメインのスレッドへ回す）。メッセージの中身は 1.21.1 と同じ。
- イベント: tick は `TickEvent`（`phase` で前後を分ける）、設定の読み込みは `ModConfigEvent.Loading`・`Reloading`、近接の倍率は `LivingHurtEvent`（1.21.1 の `LivingIncomingDamageEvent` に当たる）。`RenderLevelStageEvent` の `AFTER_WEATHER` では、イベントのポーズスタック（カメラの向き）がモデルビューにもう掛かっているので、頂点はカメラからの相対座標のまま渡し、`ScreenProjection.onFrame` にはポーズスタックの行列を渡す。
- 保存データ: プレイヤーの統計は `getPersistentData()` の `PlayerPersisted` の下の `weakspot`（1.12.2 と同じ。死んでも残る）。ガイドの本・クロスボウの過剰チャージ（`weakspot_overcharge`）はアイテムの NBT。
- 届く距離: `Reach` は Forge の `canReach(pos / entity, 余裕)`（1.21.1 は `canInteractWithBlock` / `canInteractWithEntity`。47.4 の `canReachRaw` は下限の版にないので使わない）。
- 移動速度の修正は UUID で付け外しする（1.12.2 と同じ UUID）。
- 成長の対象外の初期値: 草の登録名は `minecraft:grass`（`short_grass` は Minecraft 1.20.3 から）。一覧に `minecraft:short_grass` があれば、`minecraft:grass` も対象外にする（`SyncedSettings.fromConfig`。新しい Minecraft の名前で書いた一覧でも草が外れるように）。
- 収穫: 壊すときの許可は `ForgeHooks.onBlockBreakEvent`、収穫物はそのままワールドに出す（1.20.1 の Forge に `BlockDropsEvent` はない）。
- ネザーゲート: 待ちは `Entity.portalTime`（ネザーゲートの中でだけ増える）と `getPortalWaitTime()`。
- 1.20.1 にない物（アルマジロ・ウィンドチャージ・メイス・クラフター）の処理はない。機械の「1 回の信号で複数回」はディスペンサー・ドロッパーだけ。
- 採掘の判定（積算／「破壊速度 × (経過tick+1) ≥ 0.7」・保留 1 枠）と `LeftClickBlock` の `START`・`CLIENT_HOLD` は 1.21.1 と同じ。

### 26.3 版で違う所

- 置き場所: `mc26.3/` は `mc1.21.1/` を元にしたローダーのコード。`mojmap/` のうち 26.3 で中身が変わるファイルだけを、同じパスで `mojmap26/` に置き、`mc26.3/build.gradle` の `Sync`（`syncMojmap26`・`syncMojmap26Test`）が `mojmap/` の上に重ねて `build/generated/mojmap26/` に写す（`mojmap26/` を先に並べて `EXCLUDE`。逆にするとエラーなしで `mojmap/` の版が入る。main と test の出力は兄弟にする。`Sync` は自分のソースにないファイルを消すため）。`mojmap26/` の各ファイルの先頭の `// base: <SHA-256>` は元のファイルのハッシュで、`resources/Mojmap26BaseTest`（1.12.2 のテスト）が、元が変わった写しと、元のない写しを落とす。`mojmap26/` にはローダーの import を入れない（後で 26.3 の Fabric 版が読めるように。ただし `mojmap/` が名前で参照するローダー側のクラスは Fabric 版も用意する必要がある。[roadmap.md](roadmap.md)）。
- `mojmap/` は版で名前や効き方の違う API（`RenderSystem`・`Util.getMillis`・カメラ）を直接呼ばず、`client/Draw` の `beginWorldShapes` / `endWorldShapes` / `depthTest` / `nowMillis` / `cameraPosition` / `cameraEntity` を通す（1.20.1・1.21.1 の `Draw` は前と同じ呼び出しを同じ順でする）。`Draw` で包めない型の違い（`GuiGraphics` → `GuiGraphicsExtractor`、NBT の読み出しなど）だけ `mojmap26/` に写す。
- 描画（26.3 は描く前に状態を集め、後でまとめて描く形。その場で描けない）: `Draw` は呼ぶ側の形（`begin` → `vertex` → `end` / `endLoop`）のまま、頂点を自分の中にため、`ShapeQuads` で全部を四角に組み直す（扇・帯・三角形・線の輪。帯は外・内の順で受け取り、角を一周する順に並べる。線の輪は辺ごとに細い四角で、幅の向きはワールドでは `cross(辺, 中点)`、幅は投影行列から出した 1 ピクセル分 × 距離。カメラの方を向いた辺・長さ 0 の辺は飛ばす）。
  - ワールド（深度テストあり）: `SubmitCustomGeometryEvent` の受け口で集め、`submitCustomGeometry(…, RenderTypes.debugQuads(), …)` で出す（経路 B）。`debugQuads` は OIT の pipeline も持つので、改良された透明度のオン・オフに関係なくバニラが切り替える。
  - ワールド（`depthTest(false)` の間: 水の向こうの印・透ける動物の印・光る輪・`WorldBar`）: 別にため、`PrepareRenderBuffersEvent` で GPU に送り、`RenderLevelStageEvent.AfterWeather`（改良された透明度オフ）と `OitTranslucent`（オン。段ごと）で、渡された `RenderPass` に深度テストなしの pipeline（`DEBUG_FILLED_SNIPPET` の深度なし版と `OitPipelineSet.withoutDepthTest()`。`RegisterRenderPipelinesEvent` で登録）で描く（経路 A）。2 つの一覧は次に集め始める時（受け口の最初）に空にする（経路 A は同じフレームの後で読むため）。1 フレームの順は Extract → `SubmitCustomGeometryEvent` → `PrepareRenderBuffersEvent`（26.3 のソースと実機のログで確認。どれも 1 フレームに 1 回）。
  - HUD・GUI: `beginShapes`〜`endShapes`（= `HudSpot.beginOverlay`〜`endOverlay`）の間の四角を、`endShapes` でその場で 1 つの GUI の要素（`GuiElementRenderState`、`RenderPipelines.GUI`）として、受け口で `Draw.setPose` に渡された `GuiGraphicsExtractor` に出す（重なりは呼ぶ順のまま）。GUI の pipeline は裏向きをカリングするので、四角の向きをバニラの `fill` にそろえる（カリングを切る代わり）。`setPose(null)` は出す先を消さない（`endOverlay` より前に呼ぶ所があるため）。文字は `Draw.text`（26.3 はアルファ 0 の文字を描かないので、1.21.1 までと同じくアルファ 0〜3 を不透明にそろえる）。
- 毎フレームのヒット判定と `ScreenProjection.onFrame`: `ExtractLevelRenderStateEvent`（1 フレームに 1 回。`AimSpots`・`TargetPlay` は `LOWEST` で、行列を覚えた後に回す）。行列は Extract の時点のカメラの状態から作り、画面の揺れ（歩行・被ダメージ）・吐き気・ネザーポータルのゆがみも掛ける（HUD の弱点の位置と当たり判定を画面に合わせるため）。
- 他プレイヤーの頭上のコンボ: `RenderPlayerEvent.Post` の `SubmitNodeCollector.submitText`。
- 採掘のブーストの後の破壊: `BlockEvent.BreakEvent` → `BreakBlockEvent`。**クライアントでも出る**（`MultiPlayerGameMode` から）ので、受け口は最初に `ServerPlayer` に絞る。出る場所は今も `ServerPlayerGameMode.destroyBlock` の先頭（道具の耐久が減る前）。収穫の許可は `CommonHooks.fireBlockBreak`（返り値が `BreakBlockEvent` になっただけ）。
- 非公開のメンバー: `accesstransformer.cfg` は Mojang の名前（動いているときも同じ）。`validateAccessTransformers = true` で名前の間違いをビルドで落とす。1.21.1 からの違いは、かまどの `litTimeRemaining`・`litTotalTime`・`cookingTimer`、村人の `npc.villager` への移動、`increaseMerchantCareer(ServerLevel)`、矢の `baseDamage`（読み出しのメソッドがない）。
- 手が空いているか（`HeldItems`）: 26.3 は `Item.use` / `useOn` そのものが部品で動く（`CONSUMABLE`・付け替えられる `EQUIPPABLE`・`BLOCKS_ATTACKS`・`KINETIC_WEAPON`・`BLOCK_TRANSFORMER`。斧・シャベル・クワ・防具・盾・槍・飲み物）ので、クラスの上書きに加えてこの部品で見分ける。剣・斧の判定（近接）は `SwordItem`・`AxeItem` がないのでアイテムのタグ（`ItemTags.SWORDS`・`AXES`）。
- 保存データ: 統計のアタッチメントは `serialize(MapCodec.assumeMapUnsafe(CompoundTag.CODEC))`（26.3 は `MapCodec` を取る。NeoForge は `neoforge:attachments` の `weakspot:player_data` をそのまま `MapCodec` に渡すので、1.21.1 と同じく中身のキーがその直下に並ぶ。`fieldOf` は 1 段深くなるので使わない。1.21.1 で保存したワールドでの確認はまだ）。NBT の読み出しは既定値付き（`getIntOr` など。統計の形の違いは `StatsNbt` に閉じる）。順位は `SavedDataType` で `data/weakspot/leaderboard.dat`（新しい方がないときだけ、1.21.1 までの `data/weakspot_leaderboard.dat` を読んで引き継ぐ）。
- 設定: サーバーの項目は `ModConfig.Type.LOCAL`（26.3 に `COMMON` がない。ファイルは今までどおり `config/weakspot-server.toml`）。
- 眠り: 昼夜は `WorldClock`（`doDaylightCycle` → `advance_time`、時刻を進めるのは `clockManager().setTotalTicks`。全員に送られるので自分では送らない）。
- キー: カテゴリは `KeyMapping.Category` を `RegisterKeyMappingsEvent.registerCategory` で登録（見出しの翻訳キーは `key.category.weakspot.main`。3 つの版は `key.categories.weakspot`）。画面の入力は `KeyEvent`・`MouseButtonEvent`。
- 的のアイテム: `Item.Properties` に id が要るので `registerItem` で作り、手に持ったときのモデルは `assets/weakspot/items/` の定義。レシピの材料は文字列だけの形（古い形は 26.3 のサーバーの起動で落ちる）。
- `PlayerInteractEvent.EntityInteractSpecific` は 26.3 にない（バニラの `interactAt` もない）ので、受け口がない。
- 26.3 にしかない物（新しいアイテム・生き物・ブロック）は対象にしない（1.15.0 の決定。[roadmap.md](roadmap.md)）。

## 設定

`[サーバー]` / `[クライアント]` の扱い・カテゴリ・設定の足し方は [CLAUDE.md](../CLAUDE.md) の「設定の約束事」、項目の一覧は [config.md](config.md)。

- `throw` は Java の予約語なので、フィールドは `throwing`（`@Config.Name("throw")`）。
- 項目・カテゴリを消しても、Forge は古い `weakspot.cfg` から消さない（残るのは見た目だけ）。ファイルの中身を移す仕組みは持たない（[CLAUDE.md](../CLAUDE.md) の「設定の約束事」）。
- 読み直し（`reloadFromFile`）: 起動後の `sync` は `hasChanged` の項目だけファイル → フィールドの向きになるので、読み込んだあと全項目に `set` をし直す。
