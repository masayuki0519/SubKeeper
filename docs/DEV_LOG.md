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

## 2026-07-12: Git初期化・初回コミット、サービスカタログ機能を実施

### Git初期化と初回コミット

- ビルド/テスト/lint、機密情報（password/api_key/secret/token）、署名ファイル
  （.jks/.keystore）の有無を確認し、問題なし
- `.gitignore` を整理（local.properties, .gradle/, .kotlin/, app/build/, APK/AAB,
  keystore関連, OS/エディタ一時ファイルを除外）
- `git init` 後、Phase 1〜3の全成果物を最初のコミットとして保存
  （commit: `feat: build initial subscription management app`）

### 有名サブスクからの選択登録・公式サイトを開く機能

1. データモデル拡張: `Subscription` / `SubscriptionEntity` に `serviceId` /
   `websiteUrl` / `category`（`SubscriptionCategory` enum）を追加。
   Room を version 1→2 へ上げ、`MIGRATION_1_2` で既存データを保持したまま
   新規カラムを追加（category は既定値 'OTHER'）
2. プリセットサービスカタログ（`catalog/SubscriptionCatalog`）を実装。
   動画/音楽/クラウド/ゲーム/その他 計25サービスをコード内の単一リストで管理し、
   公式サイトのURLを実装時点でWeb検索して確認（Hulu Japan, U-NEXT, ABEMA,
   LINE MUSIC, Amazon Music, Nintendo Switch Online, PlayStation Plus,
   Xbox Game Pass, Kindle Unlimited, Audibleなど）
3. サービス選択画面（`ui/select/ServiceSelectionScreen`）を実装。検索・カテゴリ絞り込み・
   「その他のサービスを手入力」導線を用意
4. 画面間の選択結果の受け渡しに `catalog/PendingServiceSelection`（Singleton）を導入し、
   Navigation Compose引数へ日本語文字列を載せる複雑さを回避
5. `domain/url/WebsiteUrlValidator` を実装し、ユーザー入力URLの正規化・検証
   （スキーム省略はhttps補完、httpはhttpsへ読み替え、不正な入力はnullでブロック）
6. 「公式サイトを開く」ボタンを編集画面に追加。`Intent.ACTION_VIEW` +
   `ActivityNotFoundException` 捕捉でクラッシュを防止。アプリ内WebViewは未使用
7. テストを追加: `WebsiteUrlValidatorTest`(7), `SubscriptionCatalogTest`(6),
   `PendingServiceSelectionTest`(4), `ServiceSelectionViewModelTest`(4),
   `SubscriptionEditViewModelTest`への追加(6), `AppDatabaseMigrationTest`(1)

### つまずいた点

- Room `MigrationTestHelper` 用にエクスポート済みスキーマを `android.sourceSets["test"]`
  の assets として登録したが、RobolectricのローカルユニットテストはAGPが生成する
  `android_merged_assets`（`mergeDebugAssets` の出力）しか見ないため見つからなかった。
  `sourceSets["debug"]` の assets に変更して解決（詳細は docs/DECISIONS.md）

### ビルド・テスト結果

- `assembleDebug`: BUILD SUCCESSFUL
- `testDebugUnitTest`: 79 tests, 0 failures
- `lintDebug`: BUILD SUCCESSFUL, Error 0 / Warning 63

### Git

2件目のコミット（`feat: add subscription service catalog and website links`）を作成
（commit: `fed4dd7`）。pushは未実施。

## 2026-07-12: 実機確認フィードバックの反映（契約開始日・リマインド選択・一覧UX改善）

実機で動作確認したユーザーからのフィードバックを受け、以下を修正した。

### 1. 「次回更新日」→「契約開始日」入力への変更

- ユーザー入力は「契約開始日」のみとし、次回更新日は契約開始日と更新頻度から
  自動計算する方式に変更（`SubscriptionEditUiState.previewNextRenewalDate` で
  保存前にプレビュー表示）
- 契約開始日が未来日の場合は `contractStartDateError` を立てて保存をブロック。
  DatePicker自体も `SelectableDates` で未来日を選択不可にした
- `RenewalDateCalculator` を全面書き換え。直前の計算結果に `plusMonths()` を
  繰り返す方式（compounding）から、契約開始日を基準に毎回サイクル数を独立計算する
  方式に変更。これにより「1/30起点の毎月更新が2月に28日へ補正された後、3月には
  30日に復帰する」という仕様を満たせるようになった（旧方式では28日に固定され続けて
  いた）。実際の挙動は `javac`/`java` で事前検証してからテストの期待値を確定させた
- Room Migration v2→v3: `contractStartDate` を安全に補完する方法がないため、
  ユーザーに確認のうえ `subscriptions` テーブルを再作成し既存データ（実機の
  テスト登録分）を破棄する方針を採用（本アプリは未リリースのため許容）

### 2. リマインド通知の選択式化

- 固定の「3日前・2日前・1日前・当日」を廃止し、`ReminderOffset`
  （1週間前/3日前/前日）から複数選択できるチェックボックスに変更。
  当日通知は行わない
- 初期値は前日のみON
- `ReminderWorker` は通知表示のみを行う単純な処理に簡素化。更新日経過後の
  次回更新日再計算・再スケジュールは日次の `ReconciliationWorker` に一本化した

### 3. カテゴリの見直しと表示修正

- 「クラウド」カテゴリを廃止し、動画/音楽/ゲーム/その他の4種類に整理
  （iCloud+, Google One, Microsoft 365, Adobe Creative Cloud, Dropbox は「その他」へ）
- カテゴリ・更新頻度のFilterChip行が画面幅を超えると文字が見切れる問題を
  `Modifier.horizontalScroll()` で解消（登録編集画面・一覧画面の両方に適用）

### 4. 一覧画面の機能追加

- 各カードから直接「公式サイトを開く」を実行できるボタンを追加
  （カードタップによる編集遷移とは独立したIconButtonのため競合しない）
- カテゴリによる絞り込みを追加し、既存の更新頻度絞り込み・検索と併用できるようにした

### つまずいた点・発見したバグ

- `openWebsite()` のテストを書く過程で、`Context.startActivity()` が
  Activity以外のContext（Application Context等）から呼ばれると
  `FLAG_ACTIVITY_NEW_TASK` 不足で `AndroidRuntimeException` を投げる実バグを発見。
  `ActivityNotFoundException` の catch では拾えない例外だったため、
  `Intent` に `FLAG_ACTIVITY_NEW_TASK` を常時付与する防御的修正を行った
- Robolectricのデフォルト挙動では `Context.startActivity()` は
  `PackageManager` の解決可否を検証せず常に成功記録するため、
  「URLを開けるアプリが無い場合」のテストは `ContextWrapper` で
  `ActivityNotFoundException` を意図的に投げさせる方式に変更した

### ビルド・テスト結果

- `assembleDebug`: BUILD SUCCESSFUL
- `testDebugUnitTest`: 104 tests, 0 failures
- `lintDebug`: BUILD SUCCESSFUL, Error 0 / Warning 63

### Git

3件目のコミット（`feat: improve renewal setup reminders and list actions`）を作成
（commit: `cb26ab2`）。pushは未実施。

## 2026-07-12: Phase 4（Compose UIテスト・アクセシビリティレビュー）

### Compose UIテスト

- `androidx.compose.ui:ui-test-junit4` / `ui-test-manifest` を `testImplementation`
  にも追加し、Robolectric上でCompose UIテストが実行できることを確認
  （実機・エミュレータ不要）。ViewModelはHiltを経由せず直接コンストラクタで生成し、
  `SubscriptionListScreen(viewModel = ...)` のように明示的に渡すことでHiltのテスト用
  セットアップ（カスタムApplication/Runner）を用意せずに済ませた
- `SubscriptionListScreenTest`（5ケース）、`SubscriptionEditScreenTest`（3ケース）を追加

### テスト作成中に判明した問題と対応

- `Card(onClick = ...)` でラップされた子要素はデフォルトでセマンティクスが
  マージされるため、カード内部のボタン等を検索するテストでは
  `useUnmergedTree = true` が必要だった
- `Dispatchers.setMain()` を呼ばない場合、`viewModelScope` のFlow更新が
  ComposeのwaitForIdle()だけでは反映されず、`shadowOf(Looper.getMainLooper()).idle()`
  を併用する必要があった
- `LazyColumn` は仮想化されるため、Robolectricの既定の画面高さでは検証したい
  アイテムがビューポート外になり見つからないことがあった。`@Config(qualifiers = ...)`
  でテスト用のウィンドウ高さを広げて解決した
- リマインドのチェックボックス行で、ラベル文字列部分をタップしても選択が
  切り替わらない実際のタップ領域不足を発見（`Checkbox`本体の小さな四角のみ反応）。
  `Modifier.toggleable(role = Role.Checkbox)` を行全体に付与して修正した
  （アプリ本体のバグ修正。Phase 4の副産物）
- `WorkManagerNotificationSchedulerTest` の1ケースが、通知時刻9:00をまたぐ時間帯に
  実行すると `SynchronousExecutor` が遅延0のWorkを即時実行し `ENQUEUED` → `SUCCEEDED`
  に遷移してしまい失敗する時刻依存のflakinessを発見。判定を「`CANCELLED`でない件数」
  に変更し、実行時刻に依存しないテストへ修正した

### アクセシビリティレビュー

実機が無いためTalkBackでの実地確認はできないが、コードレビューで以下を確認した
（詳細はdocs/TEST_PLAN.md）。

- アイコンのみの操作要素は一貫して「Icon側はcontentDescription=null、親に
  Modifier.semanticsで説明を付与」というパターンになっている
- 更新緊急度は色・アイコン形状・テキストの3つで表現しており色だけに依存していない
- 文字サイズは全て`.sp`を使用、ハードコードされたColor(0x...)はColor.kt以外に存在しない
- 軽微な指摘: 日付選択アイコンのcontentDescriptionの付与位置が他画面と不統一（低優先度）

TEST_PLAN.mdに実機確認チェックリスト（TalkBack、コントラスト目視、通知の実機動作、
再起動後の維持など）とリリース前の残課題一覧を追加した。

### ビルド・テスト結果

- `assembleDebug`: BUILD SUCCESSFUL
- `testDebugUnitTest`: 112 tests, 0 failures
- `lintDebug`: BUILD SUCCESSFUL, Error 0 / Warning 63

### Git

Phase 4の変更（Compose UIテスト追加、toggleable修正、WorkManagerテストのflaky修正、
ドキュメント更新）をコミット（commit: `55ca05b`）。pushは未実施。

## 2026-07-12: 実機確認で見つかったUI不具合の修正（縦スクロール・チップ1段表示）

### 1. 登録・編集画面が縦スクロールできず保存ボタンに到達できない

原因は `SubscriptionEditScreen` のルート `Column` にスクロール修飾子が
一切付いていなかったこと（単純な実装漏れ）。`Column + Modifier.verticalScroll()`
＋ `imePadding()` を追加し、保存ボタンの後に固定余白（24dp）も追加した。
`LazyColumn`化は項目数が固定で仮想化の恩恵が無く変更量も大きいため採用しなかった。
`Scaffold`は既定で`WindowInsets.systemBars`を`innerPadding`に含むため、
`navigationBarsPadding()`の追加は二重パディングになるとして見送った。

修正前のコードに対して実際に`performScrollTo()`が失敗することを確認したうえで
テストを追加した（一時的に修正を戻して失敗を確認 → 修正を戻して成功を確認、
という手順でテストの有効性を検証済み）。

### 2. カテゴリ「その他」の2段表示

`ServiceSelectionScreen`のカテゴリ絞り込み行だけ`Modifier.horizontalScroll()`が
付いていなかったことが判明（一覧画面・登録編集画面は前回のセッションで対応済み
だったが、この画面は対応漏れだった）。これが実機での2段表示の主要因と考えられる。

`ui/common/SingleLineFilterChipRow`という共通コンポーネントを新設し、
`horizontalScroll` + `maxLines=1` + `softWrap=false`を常時適用したうえで、
登録・編集画面／一覧画面の絞り込み／サービス選択画面のカテゴリ絞り込みの
3箇所すべてをこの共通コンポーネントに置き換えた（重複実装の解消も兼ねる）。

### つまずいた点

- Robolectricのテキストレイアウトは実機のICUベースの改行処理と完全には一致せず、
  テスト環境では極端に幅を狭めても実際の2行折り返しを再現できなかった
  （対照実験用に横スクロール・maxLines無しの素朴なRowを同条件で描画してみても
  折り返らなかった）。そのため「その他」の2段表示という症状そのものをテストで
  再現・保証することはできず、TEST_PLAN.mdにその制約を明記し、最終確認は
  実機確認チェックリストに委ねることにした

### ビルド・テスト結果

- `assembleDebug`: BUILD SUCCESSFUL
- `testDebugUnitTest`: 119 tests, 0 failures
- `lintDebug`: BUILD SUCCESSFUL, Error 0 / Warning 63

### Git

この変更はユーザーの指示を確認のうえコミットする。

## 2026-07-12: 同日計算バグの修正・更新頻度「カスタム」の追加

実機確認の結果報告を受け、契約開始日が今日の場合に次回更新日プレビューが
正しく更新されない不具合の修正と、更新頻度「カスタム」（任意の日数・週数・
か月数・年数）の追加を実施した。

### 1. 同日計算バグの修正

- `RenewalDateCalculator.nextRenewalDate()` の受理条件が `!candidate.isBefore(today)`
  （today以上なら採用）になっており、契約開始日が今日ちょうどの場合や、過去の
  契約開始日から計算した更新日がtodayと一致する場合に、todayそのものを
  次回更新日として返してしまっていた
- 受理条件を `candidate.isAfter(today)`（todayより後のみ採用）に変更し、
  ループ条件も `!candidate.isAfter(today)` に合わせて修正。これにより次回更新日は
  常に「今日より後」になることを保証する
- 回帰テストとして、契約開始日=今日（1か月/3か月/1年ごと）、過去の契約開始日から
  ちょうどtodayに一致するケース、月末契約・うるう日契約でtodayが計算上の
  更新日と一致するケースを追加した

### 2. 更新頻度「カスタム」の追加

- `RenewalFrequency` enumは `MONTHLY`/`QUARTERLY`/`YEARLY`/`CUSTOM` のみとし、
  肥大化させない方針を維持。実際の日付計算は新設した `RenewalInterval`
  （`Months(count)`/`Days(count)` の sealed class、`domain/date`配下）に一本化した
- `Subscription`/`SubscriptionEntity` に `customIntervalValue: Int?` /
  `customIntervalUnit: CustomIntervalUnit?`（`DAY`/`WEEK`/`MONTH`/`YEAR`）の
  2つのnullable列を追加。frequency=CUSTOM以外では常にnull
- `RenewalInterval.of(frequency, customIntervalValue, customIntervalUnit)` で
  frequencyと2つのカスタム列から計算用の `RenewalInterval` を組み立てる。
  週は7日換算、年は12か月換算としてMonths/Daysに正規化するため、
  `RenewalDateCalculator`/`AmountConverter` 側の変更は最小限で済んだ
- Room を version 3→4 へ上げ、`MIGRATION_3_4` で `ALTER TABLE ADD COLUMN` のみの
  非破壊的Migrationを実施（既存データを保持）。以後も破壊的Migrationは
  避ける方針とし、v2→v3の破壊的Migrationは未リリース時点の例外であったことを
  docs/DECISIONS.mdに明記した
- 登録・編集画面の更新頻度チップ行の右端に「カスタム」が追加され（既存の
  `RenewalFrequency.entries` を回すロジックのみで対応）、選択時のみ間隔の数値
  入力欄（1〜999、数字以外は自動除去）と単位選択チップ（日/週/か月/年）を表示する
- 一覧・サマリー表示は `Subscription.renewalScheduleLabel()` で
  「14日ごと」「2週間ごと」のように表示。`AmountConverter`/
  `ReconciliationWorker`/`SubscriptionListViewModel` は `subscription.renewalInterval`
  拡張プロパティ経由で `RenewalInterval` を受け取るよう修正した
- 通知（`ReminderPlanner`）は、`notifyDate` が今日以降かどうかで判定する既存ロジックが
  そのまま短周期カスタムにも対応できることを確認し、コード変更は行わずテストのみ追加した
  （例: 2日ごと更新では1週間前・3日前が自動的に除外され、前日のみ通知される）

### 検証方法

日付計算（同日判定、カスタム周期の月末維持・うるう年処理）はKotlinテストを書く前に、
Android Studio同梱JBRの`javac`/`java`で計算結果を独立に検証し、その出力をテストの
期待値としてそのまま採用した（過去のセッションから継続している手法）。

### 既存サービスカタログ拡充の調査（設計確認のみ、実装なし）

現状のカタログ管理方法・追加手順・カテゴリ/URL管理・50〜100件規模への拡張性・
JSON化の要否について調査し、docs/DECISIONS.mdに方針を記録した
（今回はカスタム周期・同日バグ修正を優先し、カタログ自体の変更は行っていない）。

### ビルド・テスト結果

- `assembleDebug`: BUILD SUCCESSFUL
- `testDebugUnitTest`: 153 tests, 0 failures
- `lintDebug`: BUILD SUCCESSFUL, Error 0 / Warning 63

### Git

4件目のコミット（`feat: add custom renewal intervals and fix same-day calculation`）を作成。pushは未実施。

## 2026-07-12: サービスカタログの拡充とお気に入り機能

実機確認で問題が無かったとの報告を受け、サービスカタログを25件→78件へ拡充し、
サービス選択画面に「お気に入り」機能を追加した。ロゴ・ブランドアイコンは
一切使用せず、文字・カテゴリ・汎用Material Iconsのみで実装する方針を継続した。

### 作業開始前の確認

- `git status`／直近5件のコミットを確認し、想定外の未コミット変更はなし
- 既存のカタログ構造（`catalog/SubscriptionCatalog` にKotlinコード直書き、25件）、
  選択→登録画面への橋渡し（`PendingServiceSelection`）を確認したうえで着手した

### 1. カタログの拡充（25件→78件）とJSON assetへの移行

- サービス一覧を `catalog/SubscriptionCatalog`（Kotlinオブジェクトへの直書き）から
  `app/src/main/assets/subscription_services.json` へ移行。新設した
  `catalog/SubscriptionCatalogLoader`（純粋なパース関数）がJSONを
  `List<PresetService>` へ変換し、`SubscriptionCatalog` は `@Singleton` の
  Hiltクラスとして起動時に一度だけ読み込む方式に変更した（理由はdocs/DECISIONS.md）
- 追加候補サービスの公式名称・URL・実際に定額課金プランが存在するかを、
  Web検索エージェントによる並行調査（動画/音楽/ゲーム、AI/書籍・仕事・その他の
  2バッチ）＋一部URLの直接フェッチ再確認で調べたうえでカタログへ反映した。
  確認日は2026年7月12日
- 実際に定額の読み放題/使い放題プランが確認できなかったサービス（LINEマンガ、
  Rakuten TV等）は追加を見送った。「Copilot Pro」のように現在は別プラン名
  （Microsoft 365 Premium）へ統合されているサービスは、確認できた現在の
  正式名称へ置き換えた
- カテゴリを4種類（動画/音楽/ゲーム/その他）から7種類（AI・書籍・マンガ・
  仕事・クリエイティブを追加）へ整理。Roomのenum列は `.name` を単なるTEXTとして
  保存しているだけでスキーマ自体は変化しないため、列挙子を追加するだけの
  この変更ではRoom Migrationは不要と判断した（バージョンはv4のまま）

### 2. お気に入り機能

- `catalog/FavoriteServiceRepository`（`@Singleton`）を新設し、
  DataStore Preferences（`stringSetPreferencesKey`）に `serviceId` の集合を
  保存する。RoomではなくDataStoreを選んだ理由、ロゴを使わない判断はdocs/DECISIONS.md参照
- `ServiceSelectionViewModel` に `SubscriptionCatalog` / `FavoriteServiceRepository`
  を注入し、検索・カテゴリ絞り込み結果を `favoriteIds` で `partition` することで
  「お気に入り」「その他のサービス」の2セクションへ安定した順序で振り分ける
  （`partition` は元のリスト順を両方の結果内で保つため、追加のソートは不要だった）
- `ServiceSelectionScreen` の各サービス行に星アイコン（`Icons.Filled.Star` /
  `Icons.Outlined.Star`。企業ロゴは使用しない）を追加。星は独立した
  `IconButton` として行内に配置しているため、星タップは行全体の
  `Card(onClick=...)` へ伝播せず、サービス選択・画面遷移を発生させない
- お気に入りが0件のときはセクション自体を非表示にし、検索・カテゴリ絞り込み中も
  条件に一致するお気に入りのみが上位表示されるようにした

### 3. UI

- カタログが78件規模になっても一覧全体を `LazyColumn` で描画しているため
  （既存の実装のまま）、全件を一度に描画することはない
- 「その他のサービスを手入力」カードは検索欄・カテゴリチップのすぐ下、
  リストの最上部付近に固定表示する既存の配置を維持し、78件の中に埋もれないようにした
- 既存の `SingleLineFilterChipRow`（横スクロール・1行固定）をそのまま使うため、
  カテゴリが4種→7種に増えても追加のUI変更は不要だった

### テスト作成中に発見・修正した問題

- `FavoriteServiceRepositoryTest` で「新しいDataStoreインスタンスから再度読み込めるか」
  を検証しようとしたところ、DataStoreが同一ファイルへの複数インスタンス同時オープンを
  禁止するガード（`IllegalStateException` at `OkioStorage.kt`）に阻まれた。
  単一JVM内でのプロセス再起動の再現は困難と判断し、代わりに「書き込みが実際に
  ディスク上のファイルへコミットされていること」を直接確認するテストに切り替えた
- `ServiceSelectionScreenTest` で、お気に入り星タップ後にUIへ反映されるまでを
  検証するテストが、Robolectricの `shadowOf(Looper.getMainLooper()).idle()` だけでは
  安定して成功しない不具合（DataStoreの実ディスクI/Oが絡む非同期処理はmain looperの
  idle()だけでは待ちきれない）を発見し、`composeRule.waitUntil` によるポーリングへ
  変更して解消した

### ビルド・テスト結果

- `assembleDebug`: BUILD SUCCESSFUL
- `testDebugUnitTest`: 180 tests, 0 failures
- `lintDebug`: BUILD SUCCESSFUL, Error 0 / Warning 66（新規追加のdatastore-preferences
  依存に対するバージョン提案が3件増えた以外は既存と同じ傾向）

### Git

この変更はユーザーの指示を確認のうえコミットする。

## 2026-07-12: Google Play公開準備 Phase A/B（アイコン・広告）

実機確認で問題が無かったとの報告を受け、Google Play公開に向けた準備を開始した。
表示名は正式に「SubKeeper」に統一（既存のstrings.xml/AndroidManifest.xmlは
既に「SubKeeper」だったため変更不要）。

### アプリアイコン

既存のノート型カード＋チェック行のアイコンを発展させ、右下に循環矢印の
小バッジを追加した案を採用（他2案との比較・採用理由はdocs/DECISIONS.md参照）。
Android 13+のテーマアイコン（モノクローム）にも対応した
（`ic_launcher_monochrome.xml` を追加し、adaptive-icon XMLに`<monochrome>`要素を追加）。

### 広告（AdMob バナー）

ホーム画面下部に固定表示するアンカー型アダプティブバナーのみを実装。
全画面広告・起動広告・リワード広告は一切使用しない。

- `com.google.android.gms:play-services-ads` を導入。公式クイックスタート記載の
  最新版25.4.0はKotlin 2.3系でコンパイルされておりプロジェクトのKotlin 2.1.20と
  非互換だったため、23.6.0へ固定した（詳細はDECISIONS.md）
- `ui/ads/HomeBannerAd.kt`: `SubscriptionListScreen`の`Scaffold.bottomBar`にのみ
  設置。読み込み失敗時はComposable自体を非表示にし空白を残さない。
  `AndroidView`の`onRelease`で`AdView.destroy()`を呼びライフサイクルに追従させる
- Debug/Releaseの広告ID分離: Debugは常にGoogle公式テストID。Releaseは
  `local.properties`/環境変数から`ADMOB_APP_ID`/`ADMOB_BANNER_UNIT_ID`を読み込み、
  両方揃っていない場合は`BuildConfig.ADS_ENABLED=false`で広告自体を無効化する
  （テストIDのまま実運用に出ることも、未設定でReleaseビルドが失敗することもない）
- `SubKeeperApplication.onCreate()`で`MobileAds.initialize()`を
  `Dispatchers.Default`上から呼び出し、起動をブロックしないようにした
- `BuildConfigAdsTest`を追加し、Debugビルドの広告設定が常にGoogle公式テストIDの
  ままであることを回帰テストとして固定した

### ビルド・テスト結果

- `assembleDebug`: BUILD SUCCESSFUL
- `testDebugUnitTest`: 182 tests, 0 failures
- `lintDebug`: BUILD SUCCESSFUL, Error 0 / Warning 67（play-services-adsのバージョン
  提案が1件増えた以外は既存と同じ傾向）

### Git

この変更はユーザーの指示を確認のうえコミットする。

## 2026-07-12: Google Play公開準備 Phase A/C（ストア掲載情報・Release設定）

Phase Aの残り（ストア掲載情報・Data safety・プライバシーポリシー）とPhase C
（署名設定・Release AAB生成）を実施した。

### ドキュメント作成（Phase A）

Google公式情報（AdMobのData disclosureページ、Play ConsoleのData safetyヘルプ、
EEA/UK/スイス向け同意管理要件、ストア掲載の文字数・画像仕様、コンテンツ
レーティング、新規個人デベロッパー向けクローズドテスト要件等）を確認したうえで
以下を作成した。

- `docs/DATA_SAFETY_DRAFT.md`: アプリ本体（収集なし）とAdMob SDK
  （デバイスID・おおよその位置情報・アプリ操作・診断情報を収集）を明確に分離。
  UMP（同意管理プラットフォーム）は v1では未導入とし、代わりにEEA/UK/スイス
  向けには非パーソナライズ広告のみに制限する方針を推奨として記載
- `docs/PRIVACY_POLICY_JA.md` / `EN.md`、`docs/privacy/index.html` /
  `en/index.html`: 提供者名・問い合わせ先は未確定のままプレースホルダとして
  明示（推測値で埋めていない）
- `docs/PLAY_STORE_LISTING_JA.md` / `EN.md`: 短い説明（JA 42文字/EN 79文字、
  いずれも80文字制限内）、詳細な説明（4,000文字制限に対して十分な余裕）。
  「通知が必ず正確な時刻に届く」等WorkManagerの性質上保証できない表現、
  「No.1」等の誇大表現、未実装機能の記載を避けた
- `docs/CONTENT_RATING_NOTES.md`: IARC質問票の想定回答整理（全年齢向けになる
  可能性が高いと想定されるが最終確定はPlay Console上でのみ可能）
- `docs/RELEASE_CHECKLIST.md`: ストアアイコン/Feature Graphic/スクリーンショット
  仕様、target API要件、64-bit対応、スクリーンショット構成案6枚、
  **新規個人デベロッパーアカウントは本番公開前に12人×14日間連続のクローズド
  テストが必須**という重要な制約を含む、Play Console上でしか実施できない
  項目の一覧を整理した

### 署名設定・Release AAB生成（Phase C）

- `docs/SIGNING_GUIDE.md` / `keystore.properties.example` を作成。実運用の
  署名鍵は作成していない（当方が勝手に生成しない方針）
- `app/build.gradle.kts`: `keystore.properties`（gitignore対象）の有無で
  `signingConfigs.release` を条件分岐。存在しない場合はReleaseビルドを
  非署名のまま継続させる
- Release の `isMinifyEnabled` / `isShrinkResources` を `true` に変更。
  Room・Hilt・DataStore・WorkManager・Compose・AdMobいずれも追加のProGuard
  keepルールなしで`bundleRelease`が成功することを確認した

### ビルド・テスト結果

- `assembleDebug`: BUILD SUCCESSFUL
- `testDebugUnitTest`: 182 tests, 0 failures
- `lintDebug`: BUILD SUCCESSFUL, Error 0 / Warning 67
- `assembleRelease`: BUILD SUCCESSFUL（非署名。minify/shrinkResources有効）
- `bundleRelease`: BUILD SUCCESSFUL（非署名AAB生成。詳細はRELEASE_CHECKLIST.md）
- `lintRelease`: BUILD SUCCESSFUL
- `testReleaseUnitTest`: 182 tests, 23 failures — いずれもReleaseバリアント
  特有のテスト実行環境の制約による既知の失敗であり、アプリの不具合ではない
  ことを確認した（詳細はDECISIONS.md/RELEASE_CHECKLIST.md）
- AABの中身検証: `assets/subscription_services.json`が含まれ、debug専用の
  Room schemaや`local.properties`・鍵情報が含まれていないことを確認

### Git

この変更はユーザーの指示を確認のうえコミットする。

## 2026-07-12: testReleaseUnitTestのDebug専用テスト分離

AdMob本番設定の反映待ちの間に、前回`testReleaseUnitTest`で確認された
「182件中23件失敗」を解消する構成整理を実施した。アプリのロジック自体に
問題は無かったが、「Debug専用のテストがReleaseでも走って失敗し続ける」
状態のままではリリース判断のたびに目視確認が必要になるため、テストの
配置を整理した。

### 実施内容

失敗していた23件（+ Releaseでもたまたま成功していた1件、計24件）が
以下の6クラスに集約されることを確認した。

- `SubscriptionEditScreenTest`（6）/ `SubscriptionListScreenTest`（5）/
  `ServiceSelectionScreenTest`（4）/ `SingleLineFilterChipRowTest`（4）:
  Compose UIテストが必要とする`ui-test-manifest`が`debugImplementation`限定
- `AppDatabaseMigrationTest`（3）: `MigrationTestHelper`用スキーマJSONが
  `sourceSets["debug"].assets`限定
- `BuildConfigAdsTest`（2）: Debugが常にGoogle公式テストIDを使うことを
  保証する、Debug専用の回帰テスト

これら6クラスを `app/src/test/java/...` から `app/src/testDebug/java/...`
へ`git mv`で移動した。AGP標準の`src/test<BuildType>/java`ソースセット規約に
従うだけで済み、`build.gradle.kts`側の追加設定は不要だった。

### 結果

- `testDebugUnitTest`: 182 tests, 0 failures（変更なし）
- `testReleaseUnitTest`: **182 → 158 tests, 0 failures**（100%成功。
  Room・DataStore・カタログ・ドメインロジック・ViewModel・通知スケジューラ等、
  Debug/Release共通ロジックを検証する158件のみが対象）

分類の詳細根拠はdocs/DECISIONS.mdの「テストのバリアント別整理」、
結果の詳細はdocs/RELEASE_CHECKLIST.mdに記載した。

### ビルド・テスト結果

- `assembleDebug`: BUILD SUCCESSFUL
- `assembleRelease`: BUILD SUCCESSFUL
- `testDebugUnitTest`: 182 tests, 0 failures
- `testReleaseUnitTest`: 158 tests, 0 failures
- `lintDebug`: BUILD SUCCESSFUL, Error 0 / Warning 67
- `lintRelease`: BUILD SUCCESSFUL, Error 0 / Warning 46

### Git

この変更はユーザーの指示を確認のうえ1コミットにまとめる。
