# 技術判断の記録

## パッケージ名

`com.subkeeper.app` を採用。ユーザーに3案（`com.subkeeper.app` / `dev.subkeeper.mobile` /
`io.github.<user>.subkeeper`）を提示し、シンプルさを理由に選定された。

## 日付計算：java.time.LocalDate を採用

- `minSdk = 26`（Android 8.0）とすることで、`java.time.*` をコアライブラリの
  デシュガリングなしでネイティブに利用できる（`java.time` はAPI 26以降で標準搭載）
- `LocalDate` はタイムゾーンを持たないカレンダー上の日付型であり、「更新日」という
  タイムゾーンに依存しない概念と一致する。端末のタイムゾーン変更に伴う更新日のズレを
  そもそも起こさない設計にできる
- `LocalDate.plusMonths(n)` は、加算後の日が対象月に存在しない場合、自動的に
  その月の最終日に補正する（例: 1/31 + 1か月 → 2/28）。この標準挙動が要件の
  「その月の最終日に補正する」と一致するため、自前の月末補正ロジックを実装していない
- 過去日付から次回更新日を求める `upcomingRenewalDate()` は、経過月数を概算して
  大きくジャンプしたのち、1サイクルずつ前進して確定させる方式にした。
  これにより極端に古い日付（例: 数年前）でもループ回数を抑えられる
- 注意点: `plusMonths` の補正は「直前の計算結果」を基準に行われるため、一度
  月末補正（例: 2/29 → 2/28）が発生すると、以後うるう年が巡ってきても
  元の日（29日）には自動的に戻らない。これは仕様上のシンプルな挙動として許容し、
  ユニットテストで明示的に検証している

## 通知方式：WorkManagerを採用（AlarmManagerではなく）

比較した選択肢:

| 方式 | 精度 | 再起動後の扱い | 権限 |
|---|---|---|---|
| AlarmManager（exact alarm） | 分・秒単位 | 自前でBOOT_COMPLETEDを実装し再設定が必要 | Android 12+で`SCHEDULE_EXACT_ALARM`が必要、ユーザーが無効化可能 |
| WorkManager | 数分〜数時間程度の遅延を許容 | 内部でRoomベースの永続化を行い自動的に再スケジュールされる | 通常の通知権限のみ |

本アプリの通知要件は「更新日の3日前・2日前・1日前・当日」という**日単位の精度**で
十分であり、秒・分単位の正確な時刻は不要と判断した。公式ドキュメントの指針
（正確な時刻が必須な場合はAlarmManager、それ以外の遅延実行が許容できる場合は
WorkManagerを推奨）に従い、WorkManagerを採用する。

実装方針（実装済み）:
- サブスクリプションごとに、リマインドタイミング（3日前/2日前/1日前/当日）に対応する
  `OneTimeWorkRequest` を一意な作業名（`reminder_{subscriptionId}_{daysBefore}`）で
  `enqueueUniqueWork(REPLACE)` を用いてスケジュールする
- `scheduleReminders()` は呼び出しの都度、対象サブスクリプションのタグ
  (`subscription_{id}`) に紐づく既存Workを全てキャンセルしてから再設定する。
  これにより編集でリマインド件数が減った場合（例: 4件→1件）でも古いWorkが
  残り続けることがない
- 削除時は `cancelReminders()` でタグ単位に一括キャンセルする
- WorkManager自体のスケジュールは端末再起動・アプリ更新をまたいでも
  永続化されるが、`setInitialDelay` は経過時間（elapsed realtime）ベースであり、
  端末の日付やタイムゾーンを変更しても遅延時間そのものは追従しない。この弱点を
  補うため、`ReconciliationWorker` を日次の `PeriodicWorkRequest`
  （`enqueueUniquePeriodicWork` + `KEEP`）としてアプリ起動時に登録し、
  全サブスクリプションの次回更新日とリマインドを毎日再計算・再スケジュールする
- 更新日当日(daysBefore=0)の通知を表示した `ReminderWorker` は、その場で
  `RenewalDateCalculator.nextRenewalDate()` を呼んで次回更新日を計算し、
  Repositoryを更新したうえで次サイクル分を再スケジュールする（「更新日経過後に
  次回分が設定される」という要件を満たす）
- 通知権限（`POST_NOTIFICATIONS`, API 33+）が無い場合、`NotificationHelper` は
  `notify()` を呼ばずに早期リターンする。WorkManager側のスケジュール自体は
  権限の有無に関わらず継続するため、後から権限が許可されれば以後のリマインドは
  正常に表示される
- 通知タップ時の画面遷移は、外部公開を伴う `manifest` の `intent-filter` を
  追加せず、Navigation Composeの `deepLinks` と `NavController.handleDeepLink()`
  をアプリ内部でのみ使う方式にした（`PendingIntent` は常に `MainActivity` を
  明示的に指定するため、OSによるURI解決は不要）

## 金額の型と換算の丸め方

サブスクリプションの金額は日本円（整数、小数点以下なし）を前提に `Long` で保持する。
将来の複数通貨対応時は、通貨コードと金額を組みにした型へ拡張する想定。

月額・年額換算（`AmountConverter`）で割り算が発生するケース（3か月額→月額、
年額→月額）は端数が出るため、`BigDecimal` + `RoundingMode.HALF_UP` で1円単位に
四捨五入する。`Double` を使わないのは、金額計算で浮動小数点誤差を避けるため。

## Room: 列挙型の永続化

`RenewalFrequency` / `SubscriptionCategory` はRoomの標準サポートにより自動的に文字列
（enum名）として保存される。専用の`TypeConverter`は不要。

## サービスカタログ：コード内の単一リストで管理（Roomへの大量固定保存はしない）

プリセットサービス（Netflix, Spotify等）は `catalog/SubscriptionCatalog` という
Kotlinオブジェクト内の `List<PresetService>` として保持し、Roomテーブルへは保存しない。
理由:
- プリセットはアプリ本体と一緒に配布される静的なマスタデータであり、ユーザーごとに
  変化しない。Roomに入れると「アプリ更新でプリセットを追加/修正する」ためだけに
  Migrationが必要になり、ユーザーデータのMigrationと無関係な変更が混ざってしまう
- サブスクリプション側は `serviceId`（プリセットのid、手入力ならnull）のみを保持し、
  表示名やURLはプリセット選択時に一度コピーする方式にした。ユーザーが選択後に
  サービス名やURLを編集しても、その後カタログ側の情報が更新されて食い違うことがない

サービス名・URLは `SubscriptionCatalog` の1箇所にのみ記述し、UI（一覧・選択画面・
通知）はすべてこの値、またはサブスクリプションにコピーされた値を参照する。

## サービス選択結果の画面間受け渡し：Navigation引数ではなくSingletonの一時保持

選択画面から登録画面へ「選んだプリセット（またはnull=手入力）」を渡す際、
Navigation Composeのルート引数にサービス名やURL（日本語・記号を含む）を
そのまま載せるとURLエンコード/デコードの実装が煩雑になるため、`@Singleton`の
`PendingServiceSelection` を用いた一時受け渡しに切り替えた。`consume()` は
一度読むと値をクリアするため、画面を再訪しても古い選択結果が意図せず
残り続けることはない。

## 公式サイトURLの検証と起動：WebsiteUrlValidator + Intent.ACTION_VIEW

- ユーザーが手入力したURLは `domain/url/WebsiteUrlValidator`（Androidに依存しない
  純粋関数）で正規化する。スキーム省略時は `https://` を補い、`http://` は
  `https://` に読み替える（要件の「原則https」に対応）。ホスト名が無いなど
  パースできない入力は `null` を返し、保存前に画面でエラー表示してブロックする
- URLを開く処理は `Intent.ACTION_VIEW` のみを使い、`ActivityNotFoundException` を
  捕捉してcrashしないようにしている。アプリ内WebViewは使わず、常に端末側の
  ブラウザ／対応アプリに委ねる。ログイン情報や個人情報を付与する処理は一切ない
- 各社のロゴ画像は初期版では同梱しない（商標・ブランドガイドライン確認が
  必要なため保留）。カテゴリラベルと汎用アイコンのみで視覚的に区別する

## テスト用ライブラリ：Robolectric + Turbine

実機・エミュレータを用意しなくても Room / WorkManager / 通知表示 /
Composeのpermission関連コードをローカルユニットテストで検証できるよう、
Robolectricを導入した（`testOptions.unitTests.isIncludeAndroidResources = true`
と組み合わせて使用）。Flow(StateFlow)の複数回の発行を検証するテストが
読みにくくなるのを避けるため、Turbineを導入している。

### 補足: Room MigrationTestHelper 用スキーマアセットの配置

`MigrationTestHelper` は `app/schemas` にエクスポートしたスキーマJSONをテスト実行時に
assetとして読み込む。当初 `android.sourceSets["test"].assets.srcDirs` に設定したが、
Robolectricのローカルユニットテストが参照する `android_merged_assets` は実際には
`mergeDebugAssets`（mainのdebugバリアント）の出力を指しており、`test` sourceSetの
assetsはそこにマージされないため見つからなかった。`android.sourceSets["debug"].assets`
に変更することで解決した（release側には影響しない）。

## Gradle / ライブラリバージョン

- AGP 8.7.2, Kotlin 2.1.20, Gradle 8.11.1（開発機に既にキャッシュされていたバージョンを
  採用し、初回ビルドのダウンロード量を抑えた）
- compileSdk / targetSdk は 35 とした。開発機のSDKには `android-36.1` も入っていたが、
  キャッシュ済みAGP 8.7.2との組み合わせで安定して動作する35を選定した
