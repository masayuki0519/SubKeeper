# SubKeeper

サブスクリプション（定額課金サービス）の契約状況をまとめて管理し、更新日をうっかり見逃さないためのAndroidアプリです。個人開発でGoogle Play向けに企画・設計・実装からリリース準備までを一人で担当しました。

- **開発期間**: 2026年7月〜（個人開発）
- **担当範囲**: 要件定義・アーキテクチャ設計・実装・テスト・ストア掲載準備を一人で担当
- **Google Play**: クローズドテスト中（下記「Play Storeリンク」参照）

## 目次

- [アプリ概要](#アプリ概要)
- [スクリーンショット](#スクリーンショット)
- [技術スタック](#技術スタック)
- [アーキテクチャ](#アーキテクチャ)
- [主要機能](#主要機能)
- [工夫した点](#工夫した点)
- [苦労した点・トラブルシューティング](#苦労した点トラブルシューティング)
- [テストについて](#テストについて)
- [ビルド方法](#ビルド方法)
- [Play Storeリンク](#play-storeリンク)
- [ドキュメント](#ドキュメント)
- [ライセンス](#ライセンス)

## アプリ概要

- サブスクリプション（サービス名・金額・契約開始日・更新頻度・メモ・公式サイトURL）を登録・編集・削除
- 更新頻度は1か月/3か月/1年ごとに加え、任意の日数・週数・月数・年数を指定できる「カスタム」に対応
- 契約開始日と更新頻度から次回更新日を自動計算（月末契約は以後も月末を維持）
- Netflix、Spotifyなど78件の有名サービスをカタログから選択して登録（名称・URLを自動入力）、または手入力
- サービス選択画面でよく使う候補を「お気に入り」登録して上位表示できる
- 一覧・編集画面から公式サイトをワンタップで開く
- リマインド通知（1週間前・3日前・前日から複数選択可）
- 次回更新日が近い順の一覧表示、月額・年額換算の支出サマリー、今月の更新予定
- サービス名検索・更新頻度・カテゴリによる絞り込み
- すべてのデータは端末内のRoomデータベースに保存（クラウド同期なし、外部送信なし）

## スクリーンショット

| 一覧・支出サマリー | サービスカタログ選択 | 登録画面（自動計算） |
|---|---|---|
| ![一覧画面](docs/play-store-assets/screenshot_1_home.png) | ![サービス選択画面](docs/play-store-assets/screenshot_2_catalog.png) | ![登録画面](docs/play-store-assets/screenshot_3_register.png) |

## 技術スタック

| 分類 | 採用技術 |
|---|---|
| 言語 | Kotlin |
| UI | Jetpack Compose, Material Design 3（ライト/ダーク対応・動的カラー） |
| アーキテクチャ | MVVM（UI → ViewModel → Repository → Room / NotificationScheduler） |
| 永続化 | Room（サブスクリプションデータ）, DataStore Preferences（お気に入り） |
| 非同期処理 | Kotlin Coroutines / Flow |
| DI | Hilt |
| 画面遷移 | Navigation Compose（ディープリンクによる通知タップ遷移含む） |
| バックグラウンド処理 | WorkManager（リマインド通知・日次リコンサイル） |
| 広告 | AdMob（バナー広告、Debug/Releaseで広告IDを分離） |
| テスト | JUnit, Robolectric, Turbine, Compose UI Test |
| ビルド | Gradle Kotlin DSL, バージョンカタログ（`libs.versions.toml`） |

対応バージョン: `minSdk 26`（Android 8.0）/ `targetSdk 35`

## アーキテクチャ

```
ui/            Compose画面 + ViewModel（画面ごとにUiStateを保持）
  common/      画面横断の表示整形・権限状態・URL起動などの小さなユーティリティ
  list/        一覧画面（検索・絞り込み・サマリー・今月の更新予定を含む）
  edit/        登録・編集画面
  select/      サービス選択画面（カタログ検索・カテゴリ絞り込み・手入力導線）
  navigation/  ルーティングとディープリンク定義
domain/        UIにもRoomにも依存しない純粋ロジック
  date/        更新日計算・リマインド日程計算
  money/       金額換算（月額・年額）
  url/         公式サイトURLの正規化・検証
data/
  model/       ドメインモデル（Subscription, RenewalFrequency, SubscriptionCategory, ReminderOffset）
  local/       Room（Entity, Dao, Database, TypeConverters, Migration）
  repository/  Repositoryインターフェースと実装
catalog/       プリセットサービスカタログ・お気に入り（DataStore）・画面間の選択結果橋渡し
notification/  通知の作成・表示・スケジューリング（WorkManager）
di/            Hiltモジュール
```

依存の方向は `ui -> data.repository -> data.local` / `ui -> domain` / `ui -> notification -> data.repository` のみに制限し、UIやRepositoryがRoomのEntityやWorkManagerを直接扱わないよう、インターフェース（`SubscriptionRepository` / `NotificationScheduler`）越しにアクセスする構成にしています。ドメインモデル（`Subscription`）とRoomのEntity（`SubscriptionEntity`）も明確に分離しています。

初期規模に対して過剰な抽象化（UseCase層の追加など）は避け、ViewModelがRepositoryとNotificationSchedulerを直接呼び出すシンプルな構成にしています。詳細は [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) を参照してください。

## 主要機能

### サブスクリプション管理・更新日の自動計算
契約開始日と更新頻度（月/年単位に加え、任意の日数・週数・月数・年数の「カスタム」）から次回更新日を自動計算します。単純に前回の計算結果へ`plusMonths()`を繰り返し適用する方式では月末補正が連鎖的に累積するバグを生むため、契約開始日を基準に毎回サイクル数を独立して計算する方式を採用し、月末契約は以後も月末を維持しつつ、月末でない契約は元の日付に復帰する仕様を実現しています。

### リマインド通知
WorkManagerによる1週間前・3日前・前日の通知（複数選択可）。日次のリコンサイルWorkerが全サブスクリプションの次回更新日とリマインドを再計算・再スケジュールすることで、端末の日付・タイムゾーン変更や取りこぼしに追従します。

### サービスカタログ・お気に入り
78件のプリセットサービス（動画/音楽/ゲーム/AI/書籍・マンガ/仕事・クリエイティブ/その他）をJSON assetから読み込み、検索・カテゴリ絞り込み・お気に入り登録（DataStore永続化）に対応しています。

### 支出サマリー・検索・絞り込み
登録件数、月額・年額換算合計、今月の更新予定額を自動集計。サービス名検索・更新頻度・カテゴリによる絞り込み（組み合わせ可能）に対応しています。

## 工夫した点

- **更新日計算の設計**: 「前回の計算結果に対して`plusMonths()`を繰り返し適用する」方式は一度月末補正（2/29→2/28等）が発生すると以後も本来の日付に戻らなくなる問題があったため、契約開始日を基準にサイクル数を毎回独立して計算する方式に変更しました。月末維持・うるう年・過去の契約開始日からの再計算をユニットテストで明示的に検証しています。
- **カスタム更新周期の拡張性**: 既存の`RenewalFrequency`enumを肥大化させず、`RenewalInterval`（`Months`/`Days`のsealed class）という別レイヤーを追加することで、月/年単位の既存ロジック（月末維持）を再利用しつつ、日/週単位の任意間隔にも対応しました。
- **通知の再スケジュール設計**: サブスクリプションIDごとに一意なタグでWorkManagerのタスクを管理し、`scheduleReminders()`は必ず既存分を解除してから再設定する方式にすることで、編集時の通知タイミング変更で重複や取りこぼしが起きないようにしています。
- **クラッシュ耐性**: サービスカタログのJSONパースは、個々のエントリが不正（必須フィールド欠落・不明なカテゴリ等）でもそのエントリだけを読み飛ばし、JSON全体が壊れていても例外を投げず空リストで復帰します。外部サイトを開く処理も`ActivityNotFoundException`を捕捉し、アプリ内WebViewを使わず常に端末側のブラウザに委ねています。
- **広告方針**: ポートフォリオとしての信頼感を優先し、全画面インタースティシャル等は使わずホーム画面下部の固定バナー1枠のみに限定。広告読み込み失敗時はComposable自体を非表示にして空白を残さないようにしています。Release用の広告IDは`local.properties`未設定時に安全側（広告非表示）にフォールバックする設計です。

## 苦労した点・トラブルシューティング

- **同日計算バグ**: 実機確認で「契約開始日を今日にすると次回更新日プレビューが正しく反映されない」不具合を発見。原因は更新日の受理条件が「今日以上なら受理」になっており、todayそのものを返してしまうケースがあったこと。「今日より後なら受理」に修正し、「次回更新日は常に今日より後」という不変条件を保証しました。
- **フォームが保存できない不具合**: 実機で、入力項目が画面に収まらず縦スクロールもできないため保存ボタンを押せない不具合を発見。ルートの`Column`にスクロール修飾子が付いていなかった単純な実装漏れが原因でした。`LazyColumn`化ではなく`Column + verticalScroll + imePadding`を選び、既存デザインへの影響を最小限に修正しました。
- **AdMob SDKとKotlinバージョンの非互換**: 公式クイックスタート記載の最新版SDK（`play-services-ads:25.4.0`）を導入したところ、KSPが「Kotlinメタデータのバイナリバージョン不一致」で失敗。SDK内部が新しいKotlinツールチェーンでコンパイルされていたことが原因と判明し、プロジェクトのKotlinバージョンと互換性のある旧バージョン（`23.6.0`）へ固定して解決しました。
- **Release専用テストの構造的な失敗**: `testReleaseUnitTest`実行時に182件中23件が失敗する事象を調査し、「アプリの不具合ではなくテスト実行環境の構造的な制約（Compose UIテストのホストActivityやRoom Migrationテスト用アセットがReleaseビルドで利用できない）」と特定。該当テストを`src/testDebug`ソースセットへ分離し、Release品質を担保するテスト（158件）とDebug専用テスト（24件）を明確に区別しました。
- **横スクロール対応漏れによるチップの2段表示**: カテゴリ・更新頻度のFilterChip行が画面幅を超えると折り返される不具合を、共通コンポーネント（`SingleLineFilterChipRow`）に集約して3画面すべてに適用。監査の結果、1画面だけ対応が漏れていたことが主要因と判明しました。

より詳細な技術的判断の経緯は [docs/DECISIONS.md](docs/DECISIONS.md)、日々の開発記録は [docs/DEV_LOG.md](docs/DEV_LOG.md) に記録しています。

## テストについて

ユニットテスト182件（Robolectricによるローカルユニットテスト含む）を実装しています。

| レイヤー | テスト手法 |
|---|---|
| `domain`（更新日計算・金額換算等） | Androidに依存しない純粋なJUnitテスト |
| `data.local`（DAO・Migration） | Robolectric + in-memory Room, `MigrationTestHelper` |
| `notification`（スケジューラ・Worker） | Robolectric + `WorkManagerTestInitHelper` |
| `catalog`（JSON読み込み・お気に入り） | Robolectric + テスト用DataStore |
| `ui`（ViewModel） | Fakeリポジトリ/スケジューラへの差し替え + Turbine（Flow検証） |
| `ui`（Compose画面） | Compose UI Test（スクロール・タップ・表示確認） |

Debug/Releaseで実行できるテスト基盤に差があるため（Compose UIテストのホストActivityやMigrationテスト用アセットがReleaseビルドでは利用できない）、Debug専用のテストは`src/testDebug`に分離し、Release品質を担保するテスト（158件）と明確に区別しています。

```bash
./gradlew testDebugUnitTest    # 全182件（Debug専用テスト含む）
./gradlew testReleaseUnitTest  # 158件（Release/Debug共通ロジックのみ）
./gradlew lintDebug            # 静的解析（Android Lint）
```

テスト方針の詳細は [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md#テスト方針)、実機確認チェックリストは [docs/TEST_PLAN.md](docs/TEST_PLAN.md) を参照してください。

## ビルド方法

```bash
# JAVA_HOMEをAndroid Studio同梱のJBRに設定
export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"    # Git Bash
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"    # PowerShell

./gradlew assembleDebug
```

`local.properties`の`sdk.dir`は開発機のAndroid SDKパスを指すため、環境に合わせて作成してください（`.gitignore`対象のためリポジトリには含まれません）。

Releaseビルドの署名鍵は本リポジトリに含めていません（`keystore.properties`は`.gitignore`対象）。署名鍵を自分で作成してビルドする手順は [docs/SIGNING_GUIDE.md](docs/SIGNING_GUIDE.md) を、AdMob本番IDの設定方法は `app/build.gradle.kts`のコメントを参照してください。鍵・本番IDが無い状態でも、Releaseビルドは非署名・広告非表示のまま成功します。

## Play Storeリンク

現在Google Playのクローズドテスト中です（新規個人開発者アカウント向けの本番公開要件を満たし次第、正式公開予定）。公開後、本セクションにストアリンクを追記します。

## ドキュメント

- [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md) — 要件定義
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — アーキテクチャ詳細
- [docs/DECISIONS.md](docs/DECISIONS.md) — 技術判断の記録（ADR相当）
- [docs/TEST_PLAN.md](docs/TEST_PLAN.md) — テスト計画・実機確認チェックリスト
- [docs/DEV_LOG.md](docs/DEV_LOG.md) — 開発ログ
- [docs/SIGNING_GUIDE.md](docs/SIGNING_GUIDE.md) — リリース署名ガイド

## ライセンス

[MIT License](LICENSE)
