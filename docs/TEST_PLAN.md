# テスト計画

実行方法: `./gradlew testDebugUnitTest`（全て Robolectric 対応のローカルユニットテストとして実行可能。エミュレータ不要）
現在の結果: Debug 182件全て成功、Release 158件全て成功（いずれもError 0件）。

## テストのソースセット構成（Debug/Release）

- `app/src/test/java/...`（共有ソースセット）: Room・DataStore・カタログ・
  ドメインロジック・ViewModel・通知スケジューラ等、Debug/Releaseの両方で
  同一に動作するロジックを検証するテスト。`testDebugUnitTest` /
  `testReleaseUnitTest` の両方で実行され、Release品質を実質的に担保する
- `app/src/testDebug/java/...`（Debug専用ソースセット）: 以下の理由により
  Debugバリアントでしか実行できない、または実行する意味がないテストを配置。
  `testReleaseUnitTest` の対象には含まれない
  - Compose UIテスト（`SubscriptionEditScreenTest`, `SubscriptionListScreenTest`,
    `ServiceSelectionScreenTest`, `SingleLineFilterChipRowTest`）:
    Compose UIテストが必要とする`androidx.compose.ui:ui-test-manifest`は
    `debugImplementation`限定の依存であり、Releaseバリアントには存在しない
  - `AppDatabaseMigrationTest`: `MigrationTestHelper`が参照するエクスポート済み
    スキーマJSONは`sourceSets["debug"].assets`にのみ含めている
    （本番アプリに開発用スキーマファイルを含めないための設計）
  - `BuildConfigAdsTest`: Debugビルドが常にGoogle公式テストIDを使うことを
    保証する、Debug専用の回帰テスト

  分類の詳細な根拠はdocs/DECISIONS.mdの「テストのバリアント別整理」を参照。

## 更新日計算（`RenewalDateCalculatorTest`）

`RenewalFrequency` ではなく `RenewalInterval`（`Months(count)` / `Days(count)`）を
引数に取る形へ全面書き換え。既存の月末・うるう年ケースに加え、以下を追加した。

- `renewalDateForCycle`: 1か月・3か月・1年ごとの通常計算、cycle=0は契約開始日そのもの
- 毎月更新の月末維持: 1/31起点（→2/28→3/31→4/30）、うるう年1/31起点（→2/29→3/31）、
  4/30起点（月末契約として扱われる→5/31→6/30）
- 毎月更新で月末契約でない場合の復帰: 1/30起点（→2/28→3/30、元の30日に戻る）
- 3か月更新: 11/30起点（→2/28→5/31）、うるう年11/30起点（→2/28→5/31）
- 1年更新: 2/29起点（→2025/2/28→2026/2/28）、2/29起点を4回更新すると2028/2/29に戻る
- `nextRenewalDate`: 契約開始日が未来/今日ちょうどの場合、複数周期経過後の直近未来の
  更新日（1か月/3か月/1年ごと）、月末契約が複数周期を経過した場合
- `daysUntil`: 通常、当日、過去日（負数）

### 同日計算バグの回帰テスト（追加）
- 契約開始日=今日の場合、1か月/3か月/1年ごとそれぞれで次回更新日が「今日+1周期」に
  なる（今日そのものを返さない）
- 過去の契約開始日から計算した更新日が「今日」とちょうど一致する場合、
  次の周期まで進めた日付を返す
- 月末契約（例: 1/31起点の毎月更新）で、今日がちょうど計算上の更新日と一致する場合も
  次の周期（月末維持）まで進める
- うるう日契約（2/29起点）で、今日がちょうど計算上の更新日と一致する場合も
  次の周期まで進める

### カスタム周期のテスト（追加）
- 日単位: 14日ごと（cycle1: 7/26、cycle2: 8/9）
- 週単位: 2週間ごと（14日ごとと同じ日付になることを確認）
- 月単位: 6か月ごとの月末維持（1/31起点 → 7/31 → 翌1/31）
- 年単位: 2年ごと（24か月）のうるう年処理（2/29起点 → 2026/2/28 → 2028/2/29）

## リマインド日程計算（`ReminderPlannerTest`）

- 1週間前・3日前・前日をすべて選択した場合は3件が計画される
- 初期値（前日のみ）の場合は1件が計画される
- 更新日当日は通知しない（要件により当日通知を廃止）
- 更新日まで1日しかない場合は前日分のみ（1週間前・3日前は既に過ぎているため除外）
- 更新日が既に過去の場合は何も計画されない
- 選択を解除すると何も計画されない
- カスタム2日周期では、1週間前・3日前が今日より前になるため除外され、前日分のみ
  計画される（既存の `!notifyDate.isBefore(today)` フィルタのみで対応でき、
  ロジック自体の変更は不要だったことを確認するための回帰テスト）
- カスタム1日周期では、前日の通知日が「今日」そのものと一致するが、フィルタは
  「今日以上」（`>=`、`>` ではない）を許容するため、この場合は計画に残る

## 金額換算（`AmountConverterTest`）

`RenewalInterval` を引数に取る形へ書き換え。

- 月額から年額、3か月額から月額・年額、年額から月額
- 端数が発生する場合の四捨五入（HALF_UP）
- カスタム周期（日単位・12で割り切れない月数など）での換算

## 通知

### Room DAO（`SubscriptionDaoTest`、Robolectric + in-memory Room）
- 挿入したデータの取得、`observeAll` の更新日昇順ソート、更新、削除
- カスタム周期の `customIntervalValue`/`customIntervalUnit` を保存・取得できる
- カスタム周期でない場合はこれらの列がnullのまま保存される

### 通知スケジューラ（`WorkManagerNotificationSchedulerTest`、Robolectric + WorkManagerTestInitHelper）
- 初期値（前日のみ）選択時は1件のWorkが設定される
- 1週間前・3日前・前日をすべて選択すると3件のWorkが設定される
- 更新日まで1日の場合は前日分のみ設定される（1週間前・3日前は既に過ぎている）
- 通知タイミングを変更すると古いWorkが解除され新しい選択で再設定される
- 通知をすべて解除すると何も設定されない
- 削除すると全てのリマインドが解除される
- カスタム周期のサブスクリプションでも選択したリマインドが設定される
- 2日ごとの短周期カスタムでは、過去になる1週間前・3日前の通知はスキップされ
  前日分のみ設定される
- カスタム周期でも `scheduleReminders()` を複数回呼び出して重複通知が発生しない

### 通知表示（`NotificationHelperTest`, 2ケース、Robolectric）
- 通知権限がない場合は例外を投げずスキップされる
- 通知権限がある場合は通知が表示される

### ReminderWorker（`ReminderWorkerTest`, 3ケース、Robolectric + TestListenableWorkerBuilder）
- 通知対象のサブスクリプションが存在すれば成功を返す（更新日当日通知を廃止したため、
  次回更新日の再計算やRepository更新は行わない設計に変更）
- オフセットが不正な場合は失敗を返す
- 対象のサブスクリプションが既に削除されていても異常終了しない

### URL起動（`UrlLauncherTest`, 2ケース、Robolectric）
- URLを開けるアプリがある場合はACTION_VIEWでそのURLを渡す
- URLを開けるアプリがない場合でも例外を投げずToastで案内する
  （`Context.startActivity` がActivity以外のContextから呼ばれた場合の
  `AndroidRuntimeException` も含めて検証。詳細はdocs/DECISIONS.md）

## ViewModel（`SubscriptionEditViewModelTest`）

- 新規登録成功時にRepositoryとNotificationSchedulerが呼ばれる
- サービス名・金額のバリデーション（空文字/不正値は保存されない）
- 契約開始日が未来日の場合は保存されずエラーになる、今日ちょうどなら保存できる
- 契約開始日を変更するとエラーがクリアされる
- 契約開始日と更新頻度から次回更新日が自動計算されて保存される
- 既存登録の編集で更新・通知再設定
- プリセット選択時にサービス名・URL・serviceId・カテゴリが画面状態へ反映される
- サービス選択後も金額・契約開始日・更新頻度が正常に保存される
- 手入力サービスも金額と契約開始日を入力して登録できる（serviceId/websiteUrlはnull）
- URL未入力でも保存できる、不正なURLは保存されずエラーになる
- スキーム省略のURLはhttpsに正規化されて保存される
- リマインド初期値は前日のみ、複数選択・解除ができる
- 選択したリマインド設定が保存内容・通知スケジューラへの引き渡しに反映される
- 既存登録の編集時に通知選択を変更すると再設定される

### カスタム周期の入力・保存（追加）
- カスタム14日ごとで保存すると `customIntervalValue=14, customIntervalUnit=DAY` で
  保存され、次回更新日が正しく計算される
- カスタム2週間ごとで保存すると、14日ごとと同じ次回更新日になる
- カスタム6か月ごとの月末契約は、更新後も月末を維持する（「今日」に依存する
  ため、保存結果は `dayOfMonth==31 || dayOfMonth==その月の最終日` の緩い条件で検証）
- カスタム間隔が空文字の場合はエラーとなり保存されない
- カスタム間隔が0の場合はエラーとなり保存されない
- カスタム間隔の入力は数字以外を除去する（例: "-5" → "5"）
- カスタム間隔の入力は3桁（999）で桁数を打ち切る（例: "12345" → "123"）
- 更新頻度をカスタムから他へ切り替えると、カスタム間隔のバリデーションは無視される
- 既存のカスタム周期サブスクリプションを編集画面で開くと、間隔の数値・単位が
  正しく画面状態へ復元される

## ViewModel（`SubscriptionListViewModelTest`, 9ケース、Turbineを使用）

- 削除時にRepositoryとNotificationSchedulerの両方が呼ばれる
- 検索クエリでサービス名を絞り込める
- 更新頻度で絞り込める
- カテゴリで絞り込める
- サービス名検索と更新頻度・カテゴリの絞り込みを同時に使用できる
- 絞り込みを解除すると全件表示に戻る
- 絞り込み結果が0件になる場合はitemsが空になる（`hasAnySubscription`はtrueのまま）
- サマリーに登録件数・月額換算合計・年額換算合計が反映される
- 登録が0件の場合 `hasAnySubscription` が false になる

## サービスカタログ・お気に入り

### URL検証（`WebsiteUrlValidatorTest`, 7ケース）
- 空文字/空白はnull（未設定）として扱う
- httpsのURLはそのまま、httpのURLはhttpsに読み替える
- スキーム省略時はhttpsを補う、前後の空白は無視する
- ホストを持たない不正な入力・ドットを含まないホストはnullとして拒否する

### カタログJSONの解析（`SubscriptionCatalogLoaderTest`, 9ケース）
`assets/subscription_services.json` のパースだけを担う純粋ロジックを検証する。
- 正常なJSONを解析できる
- JSON全体が壊れている場合・空文字列は例外を投げず空リストを返す
- id/表示名が空、URLがhttps以外、カテゴリが存在しない値のエントリは
  そのエントリだけ読み飛ばされる（オブジェクトでない要素が混ざっていても
  他の要素は正常に読み込まれる）
- 一部のエントリのみ不正な場合は正常なものだけ読み込まれる

### カタログ（`SubscriptionCatalogTest`, 9ケース、Robolectricで実際のassetsを読み込み）
- 70件以上のサービスを読み込める（実際は78件）
- サービス一覧のid重複・表示名重複がないこと
- 全サービスがhttpsのURLを持つこと、全サービスが定義済みカテゴリを持つこと
- 主要サービス（netflix, spotify, playstation_plus, chatgpt, claude,
  kindle_unlimited, microsoft_365 等）が存在すること
- カテゴリ絞り込み、名前の部分一致検索（大小文字区別なし）、該当なし、id検索
- カテゴリは動画/音楽/ゲーム/AI/書籍・マンガ/仕事・クリエイティブ/その他の7種類

### お気に入りの永続化（`FavoriteServiceRepositoryTest`, 4ケース、Robolectric + DataStore）
- お気に入りに追加すると `favoriteIds` に反映される
- 同じIDをもう一度切り替えるとお気に入りから外れる
- 複数のserviceIdを個別に管理できる
- お気に入りの変更が実際にディスク上のファイルへ書き込まれる（アプリ再起動後も
  保持される根拠。DataStoreは同一ファイルに対する複数インスタンスの同時オープンを
  許さないため、プロセス再起動そのものは単一JVM内では再現せず、書き込みが
  永続ファイルへ確実にコミットされていることを直接確認する方式にした）

### 選択結果の橋渡し（`PendingServiceSelectionTest`, 4ケース）
- setPreset→consumeで同じ内容が取得できる
- consume後は状態がクリアされる／未設定ならnull
- 手入力選択時はconsumeがnullを返す

### サービス選択画面ViewModel（`ServiceSelectionViewModelTest`, 11ケース、Robolectric + Turbine）
`SubscriptionCatalog` / `FavoriteServiceRepository` を実インスタンス
（実assets・テスト用DataStore）で構成して検証する。
- 検索クエリ・カテゴリでの絞り込み
- プリセット選択/手入力選択がPendingServiceSelectionに正しく反映される
- お気に入りに登録したサービスは上位セクション（favoriteServices）へ表示され、
  その他（otherServices）には重複しない
- お気に入りが0件の場合はfavoriteServicesが空になる
- お気に入りを切り替えるとすぐにUIへ反映される
- 検索中はお気に入りも検索条件に一致するものだけ表示される
- カテゴリ絞り込み中はそのカテゴリ内のお気に入りのみ上位表示される
- カタログに存在しないお気に入りIDが残っていてもクラッシュせず無視される

### Room Migration（`AppDatabaseMigrationTest`、MigrationTestHelper）
- v1で作成したデータがMIGRATION_1_2適用後も保持される
  （新規カラムcategoryが既定値'OTHER'で初期化され、serviceId/websiteUrlはnullになる）
- v2→v3のMigrationはテーブルを再作成し、CLOUDカテゴリを含む既存データを破棄する
  （契約開始日を安全に補完できないため。新スキーマの列が正しく作成されることも確認。
  本アプリは未リリースのため許容した例外的な対応であり、以後は非破壊的な
  Migrationを方針とする）
- v3→v4のMigration（カスタム周期カラムの追加）は `ALTER TABLE ADD COLUMN` のみの
  非破壊的Migrationであり、既存行の `serviceName`/`price`/`frequency`/`memo` 等が
  そのまま保持され、新規カラム `customIntervalValue`/`customIntervalUnit` はNULLで
  初期化されることを確認。Migration適用後に新規でCUSTOM行を挿入できることも確認
- カテゴリを4種類（VIDEO/MUSIC/GAME/OTHER）から7種類（AI/BOOKS/WORK追加）へ
  拡張した変更は、Roomの列挙型サポートが `.name` を単なるTEXTとして保存する
  だけであり、列の型・制約自体が変化しないため、Migration自体を追加していない
  （バージョンはv4のまま）。既存のDAOテスト（`SubscriptionDaoTest`）で
  MONTHLY等の既存enumが引き続き正しく保存・取得できることを確認済み。
  判断理由の詳細はdocs/DECISIONS.md参照

## Compose UIテスト（Phase 4で追加、Robolectric上で実機/エミュレータ不要）

ViewModelはHiltを経由せず直接コンストラクタで生成し、`createComposeRule()` +
`RobolectricTestRunner` で画面の描画・操作を検証する。`Card(onClick=...)` のような
clickableな親は子要素のセマンティクスをデフォルトでマージするため、カード内部の
要素を検索する際は `useUnmergedTree = true` を使用している。

### 一覧画面（`SubscriptionListScreenTest`, 5ケース）
- 登録が0件の場合は空状態メッセージが表示される
- 登録があると空状態メッセージは表示されずサービス名が表示される
- 削除アイコンをタップすると確認ダイアログが表示され削除できる
- 削除確認ダイアログでキャンセルすると削除されない
- 追加ボタンをタップするとonAddClickが呼ばれる

### 登録・編集画面（`SubscriptionEditScreenTest`, 6ケース）
- サービス名を空のまま保存するとエラーメッセージが表示される
- リマインドの初期状態は前日のみで、行をタップすると選択が切り替わる
- 保存に成功するとonSavedが呼ばれる
- 狭い画面（w360dp-h500dp）でも登録画面を縦スクロールして保存ボタンに到達し保存できる
- 狭い画面でも編集画面（既存データ読み込み）を縦スクロールして保存ボタンに到達できる
- 狭い画面で契約開始日・リマインド・更新頻度・カテゴリ・URL・メモをすべて操作した後も
  スクロールして保存でき、保存内容に正しく反映される

このテスト作成中に、リマインドのチェックボックス行がラベル文字列部分をタップしても
反応しない（Checkbox本体の小さな四角のみが反応する）という実際のタップ領域不足を
発見し、`Modifier.toggleable()` を行全体に付与して修正した
（[SubscriptionEditScreen.kt](../app/src/main/java/com/subkeeper/app/ui/edit/SubscriptionEditScreen.kt)）。

スクロール系の3ケースは、修正前のコード（`verticalScroll` 無し）に対して実際に
`performScrollTo()` が失敗することを確認したうえで追加している
（回帰テストとして意味のあることを検証済み）。

### サービス選択画面（`ServiceSelectionScreenTest`, 4ケース）
- 行本体をタップするとサービス選択が発生する（`onServiceChosen` が呼ばれる）
- お気に入り星をタップしてもサービス選択は発生しない（行タップとは独立）
- お気に入り星をタップすると塗りつぶし表示に切り替わり、お気に入りセクションへ移動する
  （DataStoreへの実ディスク書き込みが絡むため、`composeRule.waitUntil` で
  反映されるまでポーリングして待っている。単純な`idle()`だけでは
  非同期I/Oの完了を待ちきれずflakyになることを確認したうえで対策した）
- 「その他のサービスを手入力」をタップするとサービス選択が発生する

### 共通コンポーネント（`SingleLineFilterChipRowTest`, 4ケース）
- 狭い幅でも各ラベルの表示高さが1行分のままである（回帰防止の目安。下記の注意を参照）
- 選択するとonOptionSelectedが呼ばれる
- allOptionLabelを指定すると「すべて」チップが表示される／nullなら表示されない

**注意**: Robolectricのテキストレイアウトは実機のICUベースの改行処理と完全には
一致せず、この環境では極端に幅を狭めても実際の2行折り返しを再現できなかった
（ホストのフォント計測が実機と異なるための既知の制約）。そのため「その他」チップの
2段表示という実機での症状そのものを本テストで再現・保証することはできない。
適用した対策（`horizontalScroll` + `maxLines=1` + `softWrap=false`）はCompose/Android
の標準的な折り返し防止手法であり、コードレビューに基づく妥当な修正だが、
最終確認は実機で行う必要がある。

## 静的解析

`./gradlew lintDebug` を都度実行。現在 Error 0件、Warning 66件
（大半はライブラリの新バージョン提案。詳細は `app/build/reports/lint-results-debug.html`）。

## アクセシビリティ（コードレビューによる静的確認）

実機・エミュレータが無い環境のため、TalkBackでの実地確認はできていない。
以下はコードレビューによる確認結果（詳細は下記の「実機確認チェックリスト」で
別途実機検証が必要）。

- アイコンのみの操作要素（削除・追加・戻る・公式サイトを開く等）は、
  `Icon(contentDescription = null)` + 親（IconButton/Card）への
  `Modifier.semantics { contentDescription = "..." }` という一貫したパターンで
  意味のある説明を提供している
- 更新緊急度（3日以内/7日以内/通常）は、色（tint）・アイコン形状
  （NotificationsActive/Schedule/CalendarMonth）・テキスト（「残り◯日」等）の
  3つで表現しており、色だけに依存していない
- 文字サイズはすべて `.sp` を使用（`Type.kt`）しており、端末のフォントサイズ設定に追従する
- ハードコードされた `Color(0x...)` は `ui/theme/Color.kt` 以外に存在せず、
  ライト/ダーク両テーマともMaterial3のカラースキームビルダーが導出する
  コントラスト安全な値を使用している
- リマインドのチェックボックス行は `Modifier.toggleable(role = Role.Checkbox)` を
  使用し、TalkBackに正しくチェックボックスとして認識される
- 標準のMaterial3コンポーネント（IconButton, Button, FilterChip, Checkbox,
  Card）を使用しているため、タップ領域は基本的に既定の48dp基準を満たす

### 軽微な指摘（低優先度）
- `SubscriptionEditScreen.kt` の日付選択アイコンは、`IconButton` ではなく内側の
  `Icon` に直接 `contentDescription` を設定しており、他画面のパターン
  （親に設定）と一貫していない。動作上は問題ないため、次回の細部調整で統一する

## 実機確認チェックリスト（リリース前に必須）

このセッションではAndroid実機・エミュレータを使用できないため、以下は
コードレビューとユニットテストのみで検証済みであり、実機での最終確認が必要。

- [ ] TalkBackを有効にした状態での一覧・登録・編集・サービス選択画面の操作
  （特にリストカード内の複数アイコンボタンのフォーカス順序と読み上げ内容）
- [ ] ライトモード／ダークモードでの実際のコントラスト目視確認
- [ ] 狭い画面幅端末（例: 360dp）でのカテゴリ・更新頻度チップの横スクロール操作性
- [ ] 通知権限「今後表示しない」を選択した場合のアプリ内バナー表示
- [ ] 実際の通知が指定時刻（9:00）に届くこと、タップで編集画面が開くこと
- [ ] 端末再起動後もWorkManagerのリマインドが維持されること
- [ ] 日付変更・タイムゾーン変更後、日次リコンサイルにより更新日が正しく補正されること
- [ ] DatePickerの実機での操作感（未来日が選択できないことの視覚的なフィードバック）
- [ ] 一覧画面から「公式サイトを開く」をタップした際、実際にブラウザ／アプリが開くこと
- [ ] 登録・編集画面が実機で縦スクロールでき、保存ボタンまで到達できること
  （小さい画面、フォントサイズ拡大、横画面、ソフトキーボード表示中の組み合わせ）
- [ ] ソフトキーボード表示中に保存ボタンがキーボードに隠れないこと（`imePadding()`の実機挙動）
- [ ] カテゴリ7種類（動画/音楽/ゲーム/AI/書籍・マンガ/仕事・クリエイティブ/その他）、
  更新頻度チップが実機で1段表示になること（Robolectricではこの折り返し症状自体を
  再現できていないため、実機確認が必須。カテゴリが4種→7種に増えたため
  横スクロールの操作感を改めて確認する）
- [ ] フォントサイズ・表示サイズを拡大した設定でのチップ・ラベルの見え方
- [ ] サービス選択画面で78件のカタログを読み込んだ際の実際のスクロール性能・
  体感速度（`LazyColumn`を使用しているため理論上は問題ないはずだが、実機での
  体感確認は未実施）
- [ ] お気に入りの星タップの実際のタップ領域・タップ後の視覚的フィードバック
  （塗りつぶし星への切り替わりが遅延なく見えるか）
- [ ] お気に入り登録後、アプリを完全終了して再起動しても保持されていること
  （実機のプロセスKillを伴う確認。ユニットテストではディスクへの書き込み自体は
  確認済みだが、実際のアプリ再起動での確認は未実施）
- [ ] カタログに追加した78件の公式URLが実際に正しいページを開くこと
  （Web検索による確認のみのため、抜き取りで実機から開いて目視確認することを推奨。
  特に確信度「中」としたURL［Zoom, GitHub Pro, World of Warcraft, NordVPN,
  X Premium, FOD, DAZN, NHKオンデマンド, KKBOX, GeForce NOW等］は優先的に確認）

## リリース前の残課題

- 上記「実機確認チェックリスト」の実施
- サービスロゴ画像の追加（商標・ブランドガイドライン確認後）
- アプリの正式な表示名の決定（現状「SubKeeper」は仮称）
- 署名設定（リリースビルド用keystore）の準備。現状は`isMinifyEnabled = false`で
  ProGuard/R8による難読化・縮小も未検証
- Google Playストア掲載用のプライバシーポリシー・ストア掲載情報の準備
  （通知権限の利用目的説明を含む）
