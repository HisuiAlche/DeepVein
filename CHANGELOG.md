# Changelog

## 0.1.0-beta.2 (Unreleased)

- Minecraft版のJキー登録と、台を設置せずに遊べる試遊モードを廃止。設置された台でトークンまたは設定通貨を使用してください。正規の着席、解放記録、景品交換、設定変更キーは維持しています。
- MOD版とPC単体版（PC DEMO）はどちらも無料です。Minecraft不要のPC単体版では、試遊用トークン、演出図鑑、アルバム、カウンター例、景品受取の試演を引き続き利用できます。
- The Minecraft mod now requires a placed cabinet. The mod no longer offers the J shortcut or practice mode. Use tokens or the configured currency. The mod and the standalone PC demo are both free. The demo still runs without Minecraft. Existing unlocks are unchanged.
- [Forge 1.20.1 #2](https://github.com/HisuiAlche/DeepVein/issues/2) 強制切断後の再接続がタイムアウトする場合は再試行してください。 / If rejoining times out after a forced disconnect, try connecting again.

## 0.1.0-beta.1

- Forge 1.20.1 と Desktop の初期ソース、遊技・精算・観戦の回帰試験を収録。
- 日本語と英語の導入手順、ライセンスと素材クレジットを整備。
- 抽選・精算・同期処理と素材を共通化し、固定シードの回帰比較を追加。
- NeoForge 21.1.269（Minecraft 1.21.1）と 26.1.2.130（Minecraft 26.1.2）の移植試験版を追加。導入時は対応する JAR を一つだけ使用してください。
- ビルド時の素材照合と GitHub Actions による全環境の検証を追加。設定例は従来版と共通です。
- 制限事項として、実際の複数人プレイと既存ワールドの版をまたぐ移行は未検証です。更新前にバックアップを取ってください。
