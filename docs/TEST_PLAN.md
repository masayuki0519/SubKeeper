# テスト計画

実行方法: `./gradlew testDebugUnitTest`（全て Robolectric 対応のローカルユニットテストとして実行可能。エミュレータ不要）
現在の結果: 79件全て成功、Error 0件。

## 更新日計算（`RenewalDateCalculatorTest`, 17ケース）

- 1か月・3か月・1年ごとの通常計算
- 月末補正: 1/31 + 1か月（平年/うるう年）、11/30 + 3か月
- うるう年: 2/29 + 1年、2/29から複数回更新した場合の挙動（一度補正された28日が以後も維持される仕様を明記）
- 過去の日付からの再計算（`upcomingRenewalDate`）: 1か月/3か月/1年ごと、月末をまたぐケース、
  更新日が未来の場合は変更しないケース、更新日がちょうど今日の場合
- 残り日数計算（`daysUntil`）: 通常、当日、過去日（負数）

## リマインド日程計算（`ReminderPlannerTest`, 4ケース）

- 更新日が十分先の場合は4件（3日前/2日前/1日前/当日）が計画される
- 更新日まで1日の場合は1日前・当日の2件のみ計画される（過去分は除外）
- 更新日が今日の場合は当日分のみ
- 更新日が既に過去の場合は何も計画されない

## 金額換算（`AmountConverterTest`, 9ケース）

- 月額から年額、3か月額から月額・年額、年額から月額
- 端数が発生する場合の四捨五入（HALF_UP）

## 通知

### Room DAO（`SubscriptionDaoTest`, 4ケース、Robolectric + in-memory Room）
- 挿入したデータの取得、`observeAll` の更新日昇順ソート、更新、削除

### 通知スケジューラ（`WorkManagerNotificationSchedulerTest`, 4ケース、Robolectric + WorkManagerTestInitHelper）
- 登録時にリマインド件数分のWorkが設定される
- 更新日が今日の場合は当日分のみ設定される
- 編集で日付が変わると古いWorkが解除され新しい内容で再設定される
- 削除すると全てのリマインドが解除される

### 通知表示（`NotificationHelperTest`, 2ケース、Robolectric）
- 通知権限がない場合は例外を投げずスキップされる
- 通知権限がある場合は通知が表示される

### ReminderWorker（`ReminderWorkerTest`, 3ケース、Robolectric + TestListenableWorkerBuilder）
- 更新日当日の通知後は次回更新日が計算されRepositoryが更新され、次回分の通知が再設定される
- 更新日より前の通知では次回更新日を変更しない
- 対象のサブスクリプションが既に削除されていても異常終了しない

### ViewModel統合（`SubscriptionListViewModelTest`, `SubscriptionEditViewModelTest`）
- 削除時にRepositoryとNotificationSchedulerの両方が呼ばれる
- 新規登録時にRepository.add / NotificationScheduler.scheduleRemindersが呼ばれる
- 既存の編集時はRepository.update / NotificationScheduler.scheduleReminders（再設定）が呼ばれる
- サービス名・金額のバリデーション（空文字/不正値は保存されない）

## ViewModel（`SubscriptionListViewModelTest`, 5ケース、Turbineを使用）

- 検索クエリでサービス名を絞り込める
- 更新頻度で絞り込める
- サマリーに登録件数・月額換算合計・年額換算合計が反映される
- 登録が0件の場合 `hasAnySubscription` が false になる
- 削除時の連動動作（上記「通知」セクションと重複するため詳細は割愛）

## サービスカタログ

### URL検証（`WebsiteUrlValidatorTest`, 7ケース）
- 空文字/空白はnull（未設定）として扱う
- httpsのURLはそのまま、httpのURLはhttpsに読み替える
- スキーム省略時はhttpsを補う、前後の空白は無視する
- ホストを持たない不正な入力・ドットを含まないホストはnullとして拒否する

### カタログ（`SubscriptionCatalogTest`, 6ケース）
- サービス一覧のid重複がないこと、全サービスがhttpsのURLを持つこと
- カテゴリ絞り込み、名前の部分一致検索（大小文字区別なし）、該当なし、id検索

### 選択結果の橋渡し（`PendingServiceSelectionTest`, 4ケース）
- setPreset→consumeで同じ内容が取得できる
- consume後は状態がクリアされる／未設定ならnull
- 手入力選択時はconsumeがnullを返す

### サービス選択画面ViewModel（`ServiceSelectionViewModelTest`, 4ケース、Turbineを使用）
- 検索クエリ・カテゴリでの絞り込み
- プリセット選択/手入力選択がPendingServiceSelectionに正しく反映される

### 登録画面ViewModelへのカタログ統合（`SubscriptionEditViewModelTest`, 追加6ケース）
- プリセット選択時にサービス名・URL・serviceId・カテゴリが画面状態へ反映される
- 手入力サービスも金額・更新日・更新頻度を入力して登録できる（serviceId/websiteUrlはnull）
- URL未入力でも保存できる、不正なURLは保存されずエラーになる
- スキーム省略のURLはhttpsに正規化されて保存される

### Room Migration（`AppDatabaseMigrationTest`, 1ケース、MigrationTestHelper）
- v1で作成したデータがMIGRATION_1_2適用後も保持される
- 新規カラム（category）が既定値'OTHER'で初期化され、serviceId/websiteUrlはnullになる

## 静的解析

`./gradlew lintDebug` を都度実行。現在 Error 0件、Warning 63件
（大半はライブラリの新バージョン提案。詳細は `app/build/reports/lint-results-debug.html`）。

## Phase 4で追加予定

- Compose UIテスト（`ui-test-junit4`は導入済み。空状態/削除ダイアログ/検索絞り込み/
  サービス選択の操作フローなど）
- アクセシビリティの手動確認（TalkBack、コントラスト、タップ領域）
