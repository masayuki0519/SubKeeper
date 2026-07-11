# 開発ログ

## 2026-07-11: Phase 1 実施

### 実施内容

1. 現状調査
   - `SubKeeper` フォルダは空、Gitリポジトリ未初期化
   - Android Studio（内蔵JBR/OpenJDK 21）、Android SDK（platforms 35/36.1、
     build-tools 34/36.1/37）が導入済みであることを確認
   - Gradleキャッシュに 8.11.1 が存在することを確認し採用
2. package name を `com.subkeeper.app` に決定（ユーザー選定）
3. Gradleプロジェクト基盤を新規作成（Kotlin DSL、バージョンカタログ、Gradle Wrapper 8.11.1）
4. Room データモデル（`SubscriptionEntity` / `SubscriptionDao` / `AppDatabase`）を実装
5. ドメインモデル（`Subscription` / `RenewalFrequency`）とRepository層、Hilt DIモジュールを実装
6. 更新日計算ロジック（`RenewalDateCalculator`）を実装し、17件のユニットテストを作成
   - java.time の `plusMonths` の月末補正挙動を実際に `javac`/`java` で検証したうえで
     テストの期待値を確定させた
7. 一覧画面（`SubscriptionListScreen`）、登録・編集画面（`SubscriptionEditScreen`）を
   Jetpack Compose / Material3 で実装。削除確認ダイアログ、空状態画面、
   3日以内/7日以内の視覚的区別（色・アイコン・テキスト併用）を含む
8. `./gradlew assembleDebug` / `testDebugUnitTest` / `lintDebug` が全て成功することを確認
   - `mipmap-anydpi-v26` を lint 指摘に従い `mipmap-anydpi` にリネームしたところ
     AAPTのリンクエラーが発生したため元に戻した（アダプティブアイコンは
     `-v26` 修飾子が実質必須という既知の lint 誤検知）

### ビルド・テスト結果

- `assembleDebug`: BUILD SUCCESSFUL
- `testDebugUnitTest`: 17 tests, 0 failures
- `lintDebug`: BUILD SUCCESSFUL, Error 0 / Warning 63（主にライブラリバージョン提案）

### 未実施（Phase 2以降）

- 通知（WorkManager）、通知権限対応
- 支出サマリー、今月の更新予定、検索・絞り込み
- ダークモード最終調整、アクセシビリティレビュー、総合テスト

### Git

コミットはユーザーの許可を得るまで実施していない。

## 2026-07-12: Phase 2・Phase 3 実施

Phase 1完了報告に対し、初期版の必須機能（通知・支出サマリー・検索絞り込み・
関連テスト）が未実装であるとのフィードバックを受け、Phase 2/3を続けて実施した。

### 実施内容

1. 金額換算ロジック（`domain/money/AmountConverter`）を実装し、9件のユニットテストを作成
   （月額⇄年額、3か月額⇄月額・年額、端数のHALF_UP丸めを含む）
2. リマインド日程計算（`domain/date/ReminderPlanner`）を実装し、4件のユニットテストを作成
3. 通知基盤を実装
   - `NotificationHelper`（チャンネル作成・通知表示、権限が無い場合は無害にスキップ）
   - `ReminderWorker`（HiltWorker。当日通知後に次回更新日を計算し再スケジュール）
   - `ReconciliationWorker`（日次PeriodicWork。日付/タイムゾーン変更や取りこぼしに対応）
   - `NotificationScheduler` / `WorkManagerNotificationScheduler`
   - `SubKeeperApplication` を `Configuration.Provider` 化し `HiltWorkerFactory` を設定、
     `AndroidManifest.xml` でWorkManagerの自動初期化を無効化
   - 通知タップ時にディープリンクで編集画面を開くよう `MainActivity` / `NavHost` を修正
4. `SubscriptionEditViewModel` / `SubscriptionListViewModel` に通知スケジューリングを統合
   （登録・編集で再設定、削除で解除）
5. 通知権限UI（`rememberNotificationPermissionState`、一覧画面の案内バナー）を実装
6. 支出サマリー（登録件数・月額換算合計・年額換算合計・今月の更新予定額）と
   「今月の更新予定」セクションを一覧画面に追加
7. サービス名検索・更新頻度絞り込みを `SubscriptionListViewModel` と一覧画面に追加
8. テストを追加
   - Room DAOテスト（Robolectric + in-memory Room、4件）
   - 通知スケジューラテスト（Robolectric + WorkManagerTestInitHelper、4件）
   - 通知表示テスト（Robolectric、権限あり/なしの2件）
   - ReminderWorkerテスト（TestListenableWorkerBuilder、3件）
   - ViewModelテスト（`FakeSubscriptionRepository` / `FakeNotificationScheduler` +
     Turbine、SubscriptionListViewModel 5件・SubscriptionEditViewModel 4件）
   - Robolectric / Turbine をテスト依存に追加
9. lint指摘（`InlinedApi`, `ObsoleteSdkInt`）を修正
   - `NotificationHelper.ensureChannel` の不要な `SDK_INT < O` チェックを削除
   - `NotificationPermission.kt` に `@SuppressLint("InlinedApi")` を付与
     （POST_NOTIFICATIONSは文字列定数参照のみで安全なため）
10. `LocalLifecycleOwner` の非推奨importを `androidx.lifecycle.compose` に修正

### テスト作成中に発見・修正した誤り

- `ReminderPlanner`・`WorkManagerNotificationScheduler` のテストで、
  「更新日まで1日」の場合に期待するリマインド件数を1件と誤って想定していたが、
  実装（`notifyDate.isBefore(today)` で当日を含めて判定）に従うと1日前・当日の
  2件が正しい。実装ではなくテスト側の期待値を修正した。

### ビルド・テスト結果

- `assembleDebug`: BUILD SUCCESSFUL
- `testDebugUnitTest`: 52 tests, 0 failures
- `lintDebug`: BUILD SUCCESSFUL, Error 0 / Warning 63

### 未実施（Phase 4）

- Compose UIテスト（画面操作フロー）
- アクセシビリティの手動確認（TalkBack、コントラスト、タップ領域）
- 総合テスト、リリース前確認

### Git

コミットはユーザーの許可を得るまで実施していない。
