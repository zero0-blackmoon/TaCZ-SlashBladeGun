# Slash Blade Gun

抜刀剣を射出する銃刀、投刀「TaCZ」を追加するMinecraft Forge modです。SlashBladeとTaCZの両方が必要です。

A Minecraft Forge mod that adds the 投刀「TaCZ」, a gun-blade that launches a SlashBlade. Requires both SlashBlade and TaCZ.

## 概要 / Overview

TaCZの銃として撃ちながら、見た目とモーションは抜刀剣そのもの。スロットに抜刀剣を装填すると、その刀自体が弾として飛び、刀の性能・SE・SAをそのまま引き継いで命中時に発動します。

It shoots like a TaCZ gun, but looks and moves like a SlashBlade. Load a blade into its slot and the blade itself is fired as the projectile, inheriting the blade's stats, SE, and SA on hit.

## 使い方 / How to use

- Hキー（変更可）で抜刀剣スロットを開き、好きな抜刀剣を1本入れる
- .50 BMGをリロードして発射。刀が抜刀状態で刃先を向けて飛ぶ
- 刀は消費されず、耐久も減らない。SAはプロウドソウル消費なしで命中ごとに発動
- スロットが空の時は黒い無銘が飛ぶ（ダメージ1）
- スニーク押しっぱなしでロックオン。視点が対象を向き、強力なオートエイムで撃てる
- ガード、エアトリック、アローリフレクター、エネミーステップ等、抜刀剣のアクションも使える
- リロード時は刀が背後に移動し、完了すると腰に構えなおす

- Press H (rebindable) to open the SlashBlade slot and insert one blade
- Reload with .50 BMG and fire: the blade flies drawn, tip first
- The blade is never consumed and takes no durability loss. SA triggers on every hit with no Proud Soul cost
- With an empty slot, a black mumei is fired instead (1 damage)
- Hold sneak to lock on: your view tracks the target with strong auto-aim
- SlashBlade actions work too: guard, Air Trick, Arrow Reflector, Enemy Step, and more
- On reload, the blade moves behind your back and returns to your hip when done

## 仕様 / Specs

- マガジン30発、rpm300、フル/セミ切替、拡散0、反動なし
- 拡張マガジンアタッチメント対応
- 刀弾はブロックに突き刺さり、寿命3秒でその場に次元斬が発生する
- addonの抜刀剣にも汎用対応（SAは影武者方式で発動を試みる）

- 30-round magazine, 300 rpm, full/semi selectable, zero spread, no recoil
- Extended magazine attachments supported
- Blade projectiles stick into blocks and spawn a Judgement Cut after 3 seconds
- Generic addon blade support (addon SAs are attempted via a shadow-player method)

## レシピ / Recipe

TaCZのガンテーブルで作成: 無銘「無名」、宝刀「付喪」結月、名刀「玄鈺」露台、枯石の大刀、魔剣「閻魔刀」、揺蕩う刀の魂結晶×64

Craft at the TaCZ gun smith table: 無銘「無名」, 宝刀「付喪」結月, 名刀「玄鈺」露台, 枯石の大刀, 魔剣「閻魔刀」, and 64x 揺蕩う刀の魂結晶

## 依存関係 / Dependencies

- Minecraft 1.20.1 / Forge 47+
- SlashBlade: Resharped 1.9.68+
- TaCZ 1.2.0+

## 対応言語 / Languages

日本語、英語、中国語（簡体字・繁体字）

Japanese, English, Chinese (Simplified / Traditional)

## ビルド方法 / Building

1. JDK 17とGradle 8.xを用意する
2. 依存modのjarを `libs/` に置く（`libs/README.md` 参照。このリポジトリには同梱しません）
3. `gradle build` を実行する

1. Install JDK 17 and Gradle 8.x
2. Place the dependency jars in `libs/` (see `libs/README.md`; they are not redistributed in this repository)
3. Run `gradle build`

## ライセンス / License

GPL-3.0。詳細は `LICENSE` を参照してください。SlashBlade由来の処理を含む部分については、`LICENSE` 内のMIT表示も参照してください。

GPL-3.0. See `LICENSE` for details, including the MIT notice for parts derived from SlashBlade.
