<img src="doc/images/icon-transparent.png" alt="" width="96" align="right">

# Weak Spot Mining（弱点破壊 Mod）

[![CurseForge](https://img.shields.io/curseforge/dt/1714015?logo=curseforge&label=CurseForge)](https://www.curseforge.com/minecraft/mc-mods/weakspot)

日本語 | [English](README.en.md)

Fortnite の資材集めにある「弱点（クリティカル）を叩くと速く壊せる」仕組みを、Minecraft に導入する Mod です。採掘・栽培・移動・弓など、様々な場面に光る円（弱点）が出現し、当てると各動作が加速します。

![採掘中の弱点とコンボの表示](doc/images/mining-combo.jpg)

## ⬇ ダウンロード

- **[CurseForge](https://www.curseforge.com/minecraft/mc-mods/weakspot)**

対応する版（Minecraft Java Edition）:

| Minecraft | ローダー | 開発・動作確認 | 備考 |
|---|---|---|---|
| **1.12.2** | Forge | 14.23.5.2860 | 古い Forge では一部の機能が動かない可能性あり |
| **1.20.1** | Forge（47.1.32 以降） | 47.1.32 | |
| **1.21.1** | NeoForge | 21.1.264 | |
| **26.3** | NeoForge（26.3.0.119 以降） | 26.3.0.119 | Java 25 が必要 |

ダウンロードのページで Minecraft の版に合う jar を選んでください。マルチプレイでは、サーバーと全員に同じ Mod バージョン（例: 1.15.x）が必要です（詳細は [doc/install.md](doc/install.md)）。1.21.1 のワールドを 26.3 で開くと、統計が引き継がれない（0 に戻る）ことがあります。

## 操作

| キー | 機能 |
|---|---|
| **K** | 弱点破壊メニュー（統計・ヒット音・弱点マーカー（種類別のオン／オフ・色・形）・設定・ガイド） |
| **HOME** | 全弱点のオン／オフ切り替え（建築中など、邪魔な時に） |
| **右クリック**（「弱点の的」を持って） | 30 秒の的当て（[詳細](doc/play.md#的当て)） |

キーは「設定 → 操作設定 → 弱点破壊」で変更できます。

## 弱点の種類

| 種類 | 操作 | 効果 |
|---|---|---|
| [採掘](doc/play.md#採掘左クリック長押し) | ブロックに照準を合わせる（掘る前から）・左クリック長押しで採掘 | 採掘速度が上昇（コンボが続くほど更に上昇）。当てたブロックを壊すと次をすぐ掘れる。破壊時に道具の耐久値が少し回復 |
| [作物・苗木](doc/play.md#作物苗木の成長素手で右クリック長押し) | 成長途中の作物・苗木に素手で右クリック長押し（しゃがむと、時間で変わるブロック全般にも） | 成長が進む |
| [収穫](doc/play.md#収穫実った作物に素手で右クリック長押し) | 実った作物に素手で右クリック長押し | 収穫と植え直しを自動で行う |
| [機械](doc/play.md#機械の加速しゃがんで素手で右クリック長押し) | かまど等の機械に、しゃがんで素手で右クリック長押し | 機械の処理が加速 |
| [動物](doc/play.md#動物素手で右クリック長押し) | 動物に素手で右クリック長押し（馬・村人等はしゃがんで） | 子供の成長・繁殖・羊毛・産卵・村人の取引回復が早まる |
| [釣り](doc/play.md#釣り浮きのまわりに照準を合わせる) | 釣り竿を持ち、浮きの周囲の弱点に照準を合わせる | 魚が早く掛かる |
| [弓](doc/play.md#弓引き絞り中に照準を合わせる) | 弓を引いている間、照準を弱点に合わせる | 引き絞りが速くなる。引き切った後は矢の威力が上昇 |
| [近接](doc/play.md#近接剣斧を持ち敵の近くで照準を合わせる) | 剣か斧を持ち、敵の近くで照準を合わせる | 力が溜まり、次の攻撃が強力なクリティカルに |
| [投擲物](doc/play.md#投擲物所持中に照準を合わせる) | エンダーパール・雪玉等を持ち、照準を合わせる | 次に投げた物が速く遠くまで飛ぶ |
| [飲食](doc/play.md#飲食飲食中に照準を合わせる) | 飲食中に照準を合わせる | 飲食時間が短縮 |
| [乗り物](doc/play.md#乗り物移動中に照準を合わせる) | 馬・豚・トロッコ・ボートで移動中に照準を合わせる | 移動速度が上昇 |
| [はしご](doc/play.md#はしご昇降中に照準を合わせる) | はしご・ツタの昇降中に照準を合わせる | 昇降速度が上昇 |
| [ダッシュ](doc/play.md#ダッシュダッシュ中に照準を合わせる) | ダッシュ中に照準を合わせる | 走行速度が上昇 |
| [エリトラ](doc/play.md#エリトラ飛行中に照準を合わせる) | エリトラで飛行中に照準を合わせる | 視線の方向へ急加速 |
| [ネザーゲート](doc/play.md#ネザーゲートゲート内で照準を合わせる) | ゲート内で照準を合わせる | 転移までの待ち時間が短縮 |
| [泳ぎ](doc/play.md#泳ぎ水中を泳ぎながら照準を合わせる) | 水中を泳ぎながら照準を合わせる | 少し突進し、泳ぐ速さが上昇 |
| [落下](doc/play.md#落下落ちている間に照準を合わせる) | 高い所から落ちている間に照準を合わせる | 落下ダメージが軽減 |
| [睡眠](doc/play.md#睡眠就寝中にマーカーにカーソルを重ねる) | 夜にベッドで就寝中、画面のマーカーにカーソルを重ねる | 時間が進み、朝が早く来る |
| [エンチャント](doc/play.md#エンチャントエンチャント台の画面でマーカーをクリック) | エンチャント台の画面のマーカーをクリック | 3 つの候補を再抽選（消費なし） |

連続して当てると**コンボ**が繋がり、ヒット音の音階が上昇します。成長・収穫・機械・動物は、右クリックで何もしないアイテム（ツルハシ・棒など）を持ったままでも出ます。種類別の詳細は [doc/play.md](doc/play.md)。

## 最近の更新

### 1.15.0

- Minecraft 26.3 + NeoForge に対応（1.21.1 版と同じ機能。26.3 で増えた物は対象外）。1.21.1 のワールドを 26.3 で開くと、統計が引き継がれない（0 に戻る）ことがあります
- 1.14.x とは接続不可（サーバーと全員を 1.15.x に）

### 1.14.0

- シングルプレイ・LAN のホストで、近接・投擲・弓の溜めと弓・食事の加速が効かなかった不具合を修正（3 つの版）。アドベンチャーモードでは弱点を出さないように（3 つの版）。1.12.2 版の `/weakspot top`・子供の繁殖を修正
- 1.13.x とは接続不可（サーバーと全員を 1.14.x に）

### 1.13.8

- サーバー側の不具合の修正と内部の整理。通信内容・保存データに変更なし。1.13.x 同士は接続可能

## もっと詳しく

| 文書 | 内容 |
|---|---|
| [doc/play.md](doc/play.md) | 詳しい遊び方（種類別・ヒット音・コンボ・統計・弱点マーカー・節目・マルチプレイ） |
| [doc/install.md](doc/install.md) | 導入（導入先・更新時の注意） |
| [doc/config.md](doc/config.md) | 設定の一覧・管理コマンド |
| [doc/development.md](doc/development.md) | 開発（ビルド・リリースの手順） |
| [doc/architecture.md](doc/architecture.md) | 仕組み（開発者向け） |
| [doc/roadmap.md](doc/roadmap.md) | 今後の予定 |
| [doc/spec/README.md](doc/spec/README.md) | 仕様書の一覧 |
| [CHANGELOG.md](CHANGELOG.md) | 更新履歴 |

**不具合報告**: ゲーム内のチャットで `/weakspot bug` と入力すると、報告方法と環境情報が表示されます（[issue](https://github.com/zeusisgood/weakspot/issues) に送信できます）。

## ライセンス

[MIT License](LICENSE)。

- **Modpack への同梱は自由**です。許可や連絡は不要ですが、[issue](https://github.com/zeusisgood/weakspot/issues/new/choose)（「Modpack の報告」）で教えてもらえると励みになります。
- 紹介や共有の際は、[CurseForge のページ](https://www.curseforge.com/minecraft/mc-mods/weakspot)へのリンクで案内していただけると助かります。

## 作者について

VRChat向けのペットスライム「Nyaimu」も作っています。Minecraft向けには無料テクスチャパック [Nyaimu Slimeball Texture](https://www.curseforge.com/minecraft/texture-packs/nyaimu-slimeball-texture) もあります。

- BOOTH: [https://zeusisgood.booth.pm/items/5036167](https://zeusisgood.booth.pm/items/5036167)
- Jinxxy（海外向け）: [https://jinxxy.com/zeusisgood/nyaimu](https://jinxxy.com/zeusisgood/nyaimu)
- X: [@zeus_isgood](https://x.com/zeus_isgood)
- Website: [https://zeusisgood.dev/](https://zeusisgood.dev/)
