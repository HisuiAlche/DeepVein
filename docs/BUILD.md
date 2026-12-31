# ビルド・検証・配布手順

## 必要な環境

Git、Python 3.10 以上、対象の JDK を用意します。初回は Gradle、Minecraft、各ローダーの依存関係を取得するためインターネット接続が必要です。素材、設定例、ビルド用 Wrapper は Git に含まれます。外部の素材フォルダーや手作業で補うファイルはありません。

| 対象 | JDK | Wrapper | 出力 |
| --- | --- | --- | --- |
| Desktop | 17 | Python | build/dist |
| Forge 47.4.20 / 1.20.1 | 17 | 8.8 | build/libs |
| NeoForge 21.1.269 / 1.21.1 | 21 | 9.2.1 | neoforge-1.21.1/build/libs |
| NeoForge 26.1.2.130 / 26.1.2 | 25 | 9.2.1 | neoforge-26.1/build/libs |

ForgeGradle は 6.0.54、NeoForge ModDevGradle は 2.0.152。26.1.2 のアセット取得には JDK 21 も必要です。環境変数 JAVA21_HOME にそのインストール先を指定します。JAVA_HOME と PATH の先頭は対象の JDK に切り替えます。Windows では以下の ./gradlew を .\\gradlew.bat に、python3 を python に読み替えます。

## 新しい clone での再現

GitHub の対象リポジトリで Code から取得した HTTPS URL を使い、空の場所に git clone します。clone のルートで次を実行します。Gradle キャッシュも新しくする場合は GRADLE_USER_HOME に空のディレクトリの絶対パスを指定します。

```sh
python3 tools/resources.py desktop forge-1.20.1 neoforge-1.21.1 neoforge-26.1 --tracked
python3 tools/test_resources.py
# JDK 17
./gradlew -PhallTests runGameTestServer
./gradlew clean build
python3 tools/build.py --test --zip
# JDK 21
./neoforge-1.21.1/gradlew -p neoforge-1.21.1 -PhallTests runGameTestServer
./neoforge-1.21.1/gradlew -p neoforge-1.21.1 clean build
# JDK 25 + JAVA21_HOME
./neoforge-26.1/gradlew -p neoforge-26.1 -PhallTests runGameTestServer
./neoforge-26.1/gradlew -p neoforge-26.1 clean build
git status --short
```

ルートの clean は Desktop の出力も消すため、この順序で実行します。テスト用ワールドは各 build/test-world に生成します。配布ビルドでは -PhallTests を外します。Desktop では設定 1〜6 で各 10 万回の当選系列、ST 進行、残高と精算の結果を tests/baseline.txt と比較します。

各ビルドは tools/resources.sha256 と実ファイルを比較し、完成した JAR の収録先と内容を再検査します。欠落、変更、未登録の追加はエラーです。意図的な素材更新では権利・内容・追加先を確認し、最初のコマンドの --tracked を --write に置き換えて一覧を再生成します。差分をレビューし、素材と一覧を同時にステージして --tracked を再実行します。欠落時は原本を復元してください。

## 起動とプレイ確認

各 Gradle プロジェクトで runClient、runServer を使います。独立した試験用ディレクトリ run/client と run/server を使用します。サーバーは EULA を確認して同意した場合のみ起動し、ローカル試験では server.properties の server-ip を 127.0.0.1 にします。終了はコンソールから stop で行います。

1. クライアントでタイトル画面と MOD 一覧を確認し、旧版の J キー設定を残した状態でも試遊のキー項目がなく、J で画面が開かないことを確認します。トークンを持ち、設置した台を空の手で右クリックします。盤面、フォント、ボイス、効果音、BGM と個別ミュートを確認します。
2. 同じ MOD 版の 2 人で接続し、設置者と別のプレイヤーで着席・観戦します。残高や個人音声が観戦側へ漏れないことを確認します。
3. 精算、満杯時の再受取、景品交換、カウンター、営業日切替を確認します。サーバーを停止・再起動し、履歴と残高、所有者、設定を再確認します。
4. 配布前には開発環境に加え、完成 JAR を入れた通常環境でも試します。以前のワールドは事前にバックアップしてください。

## main 更新と配布

通常の更新は main で git pull --ff-only 後、対象をテストし、git add で必要な変更だけを選びます。git diff --cached で内容を確認し、git commit と git push origin main を行います。旧版修正は対象タグから短命のブランチを作ります。

Actions の Build から Run workflow で main と対象を選択します。all では全環境を検証します。成果物を展開し、SHA256SUMS の各値を sha256sum -c または PowerShell の Get-FileHash で照合します。手動実行ではリリースを作りません。

検証済みコミットに正式版は `vX.Y.Z`、ベータ版は `vX.Y.Z-beta.N`（Nは1以上の整数）のタグを付け、そのタグだけを push します。どちらも全環境で試験します。正式版は全対象が成功するとドラフトを作成します。ベータ版は管理者が検証した4配布物、`SHA256SUMS.txt`、日英のリリースノートを使い、Pre-release として登録します。既存タグの付け直しや既存リリースの上書きは行いません。作者が対応版、更新時の注意、設定の変更点、既知の問題、導入先、ファイル名、チェックサムを確認し、必要な修正を終えてから公開を判断します。

## Translation

Run `python tools/languages.py` before refreshing the manifest. For a new locale, copy `common/src/main/resources/vein/lang/en_us.tsv` and `src/main/resources/assets/deepvein/lang/en_us.json`. Keep keys, format arguments and the ten story beats per chapter. Use `\s` for spaces at the edges. Map each voice ID to the existing timed line. Do not edit timing or audio. Add the locale to Lang, Desktop selection and the language checker. Check both long and short labels in the client and regenerate resource hashes. English is the fallback.
