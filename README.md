# SubKeeper

サブスクリプションの契約状況を管理し、更新日を忘れないためのAndroidアプリです。
表示名は暫定で「SubKeeper」としており、`app/src/main/res/values/strings.xml` の `app_name` を変更するだけで後から差し替えられます。

## アプリ概要

- サブスクリプション（サービス名・金額・契約開始日・更新頻度・メモ・公式サイトURL）を登録・編集・削除
- 更新頻度は1か月/3か月/1年ごとに加え、任意の日数・週数・月数・年数を指定できる「カスタム」に対応
- 契約開始日と更新頻度から次回更新日を自動計算（月末契約は以後も月末を維持、次回更新日は常に今日より後）
- Netflix、Spotifyなど78件の有名サービスをカタログから選択して登録（名称・URLを自動入力）、または手入力
- サービス選択画面でよく使う候補を「お気に入り」登録して上位表示できる
- 一覧・編集画面から公式サイトをワンタップで開く（外部ブラウザ／対応アプリ）
- リマインド通知（1週間前・3日前・前日から複数選択可、初期値は前日のみ）
- 次回更新日が近い順の一覧表示、月額・年額換算の支出サマリー、今月の更新予定
- サービス名検索・更新頻度・カテゴリによる絞り込み
- すべてのデータは端末内のRoomデータベースに保存（クラウド同期なし）

## 開発環境

- OS: Windows
- IDE: Android Studio
- JDK: Android Studio 同梱の JBR 21（`org.gradle.java.home` は未固定。`JAVA_HOME` に JBR パスを指定して実行）
- Android SDK: compileSdk 35 / targetSdk 35 / minSdk 26

## 使用技術

- Kotlin, Jetpack Compose, Material Design 3
- アーキテクチャ: MVVM（UI → ViewModel → Repository → Room / NotificationScheduler）
- Room（ローカル永続化）, DataStore Preferences（お気に入りの永続化）, Hilt（DI）,
  Navigation Compose, Coroutines/Flow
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
- 契約開始日は今日以前の日付のみ登録可能（未来日は入力エラー）

### 更新日計算
- 契約開始日と更新頻度（1か月/3か月/1年ごと、および任意の日数・週数・月数・年数の
  「カスタム」）から次回更新日を自動計算する `RenewalDateCalculator`
  （月末補正・うるう年・過去の契約開始日からの再計算に対応）
- 次回更新日は常に「今日より後」になるよう計算する（契約開始日が今日の場合や、
  過去の契約開始日から計算した更新日が今日と一致する場合も、次の周期まで進める）
- カスタム周期は `RenewalInterval`（`Months`/`Days`）という別レイヤーで表現し、
  既存の `RenewalFrequency` enumを肥大化させずに拡張できる設計にしている
  （詳細はdocs/DECISIONS.md）
- 更新日の3日以内／7日以内の視覚的な区別（色・アイコン・テキストの併用）

### 通知
- WorkManagerによるリマインド通知。1週間前・3日前・前日から複数選択可（初期値は前日のみ）
- 登録・編集・削除に連動した通知の再スケジュール／解除
- 日次リコンサイル（`ReconciliationWorker`）による次回更新日の再計算と、
  端末の日付・タイムゾーン変更への追従
- Android 13+ の通知権限リクエストと、拒否時のアプリ内バナー案内
- 通知タップでの編集画面への遷移（ディープリンク）

### 支出サマリー・検索・絞り込み
- 登録件数、月額換算合計、年額換算合計、今月の更新予定額（`AmountConverter`）
- 今月の更新予定一覧
- サービス名検索、更新頻度・カテゴリによる絞り込み（組み合わせ可能）

### サービスカタログ・お気に入り・公式サイト連携
- 動画/音楽/ゲーム/AI/書籍・マンガ/仕事・クリエイティブ/その他 計78件のプリセット
  サービス（`assets/subscription_services.json` を単一情報源として管理、詳細は
  [docs/DECISIONS.md](docs/DECISIONS.md)）
- サービス選択画面（検索・カテゴリ絞り込み・「その他を手入力」導線）
- サービス選択画面でのお気に入り登録（星アイコンのタップで切り替え、DataStoreへ永続化。
  お気に入りは検索・カテゴリ絞り込みと組み合わせても上位表示される）
- 一覧・編集画面の「公式サイトを開く」（`Intent.ACTION_VIEW`、httpsのみ、
  URLなし/開けるアプリなしでもクラッシュしない）

### その他
- ライトモード／ダークモード対応（Material3 動的カラー）
- Room DAO/Migrationテスト、ViewModelテスト、Compose UIテスト、通知スケジューラ・
  Worker・カタログ・お気に入りのテストを含む計180ユニットテスト

## 今後の予定

- Phase 4完了項目: Compose UIテスト、コードレビューによるアクセシビリティ確認
- Phase 4残課題: 実機でのTalkBack確認、通知の実機動作確認、リリース署名設定など
  （詳細は [docs/TEST_PLAN.md](docs/TEST_PLAN.md) の「実機確認チェックリスト」「リリース前の残課題」）
- 将来拡張候補（初期版未実装）: 通知タイミングのさらなるカスタマイズ、複数通貨、CSV入出力、
  Google Driveバックアップ、カレンダー連携、ホームウィジェット、支払い履歴、並べ替え、
  アプリ内課金、複数端末同期、サービスロゴ表示（商標・ブランドガイドライン確認後）など
  （詳細は [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md)）

詳細は [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md)、[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)、[docs/DECISIONS.md](docs/DECISIONS.md)、[docs/TEST_PLAN.md](docs/TEST_PLAN.md)、[docs/DEV_LOG.md](docs/DEV_LOG.md) を参照してください。
