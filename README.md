# SubKeeper

サブスクリプションの契約状況を管理し、更新日を忘れないためのAndroidアプリです。
表示名は暫定で「SubKeeper」としており、`app/src/main/res/values/strings.xml` の `app_name` を変更するだけで後から差し替えられます。

## アプリ概要

- サブスクリプション（サービス名・金額・次回更新日・更新頻度・メモ）を登録・編集・削除
- 更新日の3日前・2日前・1日前・当日にリマインド通知（WorkManager）
- 次回更新日が近い順の一覧表示、月額・年額換算の支出サマリー、今月の更新予定
- サービス名検索・更新頻度による絞り込み
- すべてのデータは端末内のRoomデータベースに保存（クラウド同期なし）

## 開発環境

- OS: Windows
- IDE: Android Studio
- JDK: Android Studio 同梱の JBR 21（`org.gradle.java.home` は未固定。`JAVA_HOME` に JBR パスを指定して実行）
- Android SDK: compileSdk 35 / targetSdk 35 / minSdk 26

## 使用技術

- Kotlin, Jetpack Compose, Material Design 3
- アーキテクチャ: MVVM（UI → ViewModel → Repository → Room / NotificationScheduler）
- Room（ローカル永続化）, Hilt（DI）, Navigation Compose, Coroutines/Flow
- WorkManager（通知スケジューリング。採用理由は [docs/DECISIONS.md](docs/DECISIONS.md) 参照）

## ビルド方法

```bash
# Windows PowerShell / Git Bash 共通
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"   # PowerShellの場合
export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"    # Git Bashの場合

./gradlew assembleDebug
```

`local.properties` の `sdk.dir` は開発機の Android SDK パスを指しているため、環境が異なる場合は書き換えてください。

## テスト方法

```bash
./gradlew testDebugUnitTest   # ユニットテスト（Robolectricを含む）
./gradlew lintDebug           # 静的解析（Android Lint）
```

## 現在実装済みの機能

### サブスクリプション管理
- Room によるサブスクリプションの登録・編集・削除・一覧表示（削除確認ダイアログあり）
- 次回更新日順のソート、空状態画面

### 更新日計算
- 月末補正・うるう年・過去日付からの再計算に対応した `RenewalDateCalculator`（17ユニットテスト）
- 更新日の3日以内／7日以内の視覚的な区別（色・アイコン・テキストの併用）

### 通知
- WorkManagerによるリマインド通知（3日前・2日前・1日前・当日）
- 登録・編集・削除に連動した通知の再スケジュール／解除
- 更新日当日の通知後、次回更新日を自動計算して再スケジュール
- 日次リコンサイル（`ReconciliationWorker`）による端末の日付・タイムゾーン変更への追従
- Android 13+ の通知権限リクエストと、拒否時のアプリ内バナー案内
- 通知タップでの編集画面への遷移（ディープリンク）

### 支出サマリー・検索
- 登録件数、月額換算合計、年額換算合計、今月の更新予定額（`AmountConverter`、9ユニットテスト）
- 今月の更新予定一覧
- サービス名検索、更新頻度による絞り込み

### その他
- ライトモード／ダークモード対応（Material3 動的カラー）
- Room DAOテスト、ViewModelテスト、通知スケジューラ・Workerのテストを含む計52ユニットテスト

## 今後の予定

- Phase 4: アクセシビリティレビュー、UI微調整、総合テスト、リリース前確認
- 将来拡張候補（初期版未実装）: 通知カスタマイズ、カテゴリ分け、複数通貨、CSV入出力、
  Google Driveバックアップ、カレンダー連携、ホームウィジェット、支払い履歴、並べ替え、
  アプリ内課金、複数端末同期など（詳細は [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md)）

詳細は [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md)、[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)、[docs/DECISIONS.md](docs/DECISIONS.md)、[docs/TEST_PLAN.md](docs/TEST_PLAN.md)、[docs/DEV_LOG.md](docs/DEV_LOG.md) を参照してください。
