# テスト計画

実行方法: `./gradlew testDebugUnitTest`（全て Robolectric 対応のローカルユニットテストとして実行可能。エミュレータ不要）
現在の結果: 119件全て成功、Error 0件。

## 更新日計算（`RenewalDateCalculatorTest`, 21ケース）

- `renewalDateForCycle`: 1か月・3か月・1年ごとの通常計算、cycle=0は契約開始日そのもの
- 毎月更新の月末維持: 1/31起点（→2/28→3/31→4/30）、うるう年1/31起点（→2/29→3/31）、
  4/30起点（月末契約として扱われる→5/31→6/30）
- 毎月更新で月末契約でない場合の復帰: 1/30起点（→2/28→3/30、元の30日に戻る）
- 3か月更新: 11/30起点（→2/28→5/31）、うるう年11/30起点（→2/28→5/31）
- 1年更新: 2/29起点（→2025/2/28→2026/2/28）、2/29起点を4回更新すると2028/2/29に戻る
- `nextRenewalDate`: 契約開始日が未来/今日ちょうどの場合、複数周期経過後の直近未来の
  更新日（1か月/3か月/1年ごと）、月末契約が複数周期を経過した場合
- `daysUntil`: 通常、当日、過去日（負数）

## リマインド日程計算（`ReminderPlannerTest`, 6ケース）

- 1週間前・3日前・前日をすべて選択した場合は3件が計画される
- 初期値（前日のみ）の場合は1件が計画される
- 更新日当日は通知しない（要件により当日通知を廃止）
- 更新日まで1日しかない場合は前日分のみ（1週間前・3日前は既に過ぎているため除外）
- 更新日が既に過去の場合は何も計画されない
- 選択を解除すると何も計画されない

## 金額換算（`AmountConverterTest`, 9ケース）

- 月額から年額、3か月額から月額・年額、年額から月額
- 端数が発生する場合の四捨五入（HALF_UP）

## 通知

### Room DAO（`SubscriptionDaoTest`, 4ケース、Robolectric + in-memory Room）
- 挿入したデータの取得、`observeAll` の更新日昇順ソート、更新、削除

### 通知スケジューラ（`WorkManagerNotificationSchedulerTest`, 6ケース、Robolectric + WorkManagerTestInitHelper）
- 初期値（前日のみ）選択時は1件のWorkが設定される
- 1週間前・3日前・前日をすべて選択すると3件のWorkが設定される
- 更新日まで1日の場合は前日分のみ設定される（1週間前・3日前は既に過ぎている）
- 通知タイミングを変更すると古いWorkが解除され新しい選択で再設定される
- 通知をすべて解除すると何も設定されない
- 削除すると全てのリマインドが解除される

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

## ViewModel（`SubscriptionEditViewModelTest`, 19ケース）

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

## サービスカタログ

### URL検証（`WebsiteUrlValidatorTest`, 7ケース）
- 空文字/空白はnull（未設定）として扱う
- httpsのURLはそのまま、httpのURLはhttpsに読み替える
- スキーム省略時はhttpsを補う、前後の空白は無視する
- ホストを持たない不正な入力・ドットを含まないホストはnullとして拒否する

### カタログ（`SubscriptionCatalogTest`, 6ケース）
- サービス一覧のid重複がないこと、全サービスがhttpsのURLを持つこと
- カテゴリ絞り込み、名前の部分一致検索（大小文字区別なし）、該当なし、id検索
- カテゴリは動画/音楽/ゲーム/その他の4種類（クラウド系サービスはその他に統合済み）

### 選択結果の橋渡し（`PendingServiceSelectionTest`, 4ケース）
- setPreset→consumeで同じ内容が取得できる
- consume後は状態がクリアされる／未設定ならnull
- 手入力選択時はconsumeがnullを返す

### サービス選択画面ViewModel（`ServiceSelectionViewModelTest`, 4ケース、Turbineを使用）
- 検索クエリ・カテゴリでの絞り込み
- プリセット選択/手入力選択がPendingServiceSelectionに正しく反映される

### Room Migration（`AppDatabaseMigrationTest`, 2ケース、MigrationTestHelper）
- v1で作成したデータがMIGRATION_1_2適用後も保持される
  （新規カラムcategoryが既定値'OTHER'で初期化され、serviceId/websiteUrlはnullになる）
- v2→v3のMigrationはテーブルを再作成し、CLOUDカテゴリを含む既存データを破棄する
  （契約開始日を安全に補完できないため。新スキーマの列が正しく作成されることも確認）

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

`./gradlew lintDebug` を都度実行。現在 Error 0件、Warning 63件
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
- [ ] カテゴリ「その他」を含む4種のFilterChip、更新頻度チップが実機で1段表示になること
  （Robolectricではこの折り返し症状自体を再現できていないため、実機確認が必須）
- [ ] フォントサイズ・表示サイズを拡大した設定でのチップ・ラベルの見え方

## リリース前の残課題

- 上記「実機確認チェックリスト」の実施
- サービスロゴ画像の追加（商標・ブランドガイドライン確認後）
- アプリの正式な表示名の決定（現状「SubKeeper」は仮称）
- 署名設定（リリースビルド用keystore）の準備。現状は`isMinifyEnabled = false`で
  ProGuard/R8による難読化・縮小も未検証
- Google Playストア掲載用のプライバシーポリシー・ストア掲載情報の準備
  （通知権限の利用目的説明を含む）
