# 技術判断の記録

## パッケージ名

`com.subkeeper.app` を採用。ユーザーに3案（`com.subkeeper.app` / `dev.subkeeper.mobile` /
`io.github.<user>.subkeeper`）を提示し、シンプルさを理由に選定された。

## 同日計算バグの修正：受理条件を「今日以上」から「今日より後」へ

実機確認で、契約開始日を今日にすると次回更新日プレビューが正しく反映されない不具合が
報告された。原因は `RenewalDateCalculator.nextRenewalDate()` の受理条件が
`!candidate.isBefore(today)`（today以上なら受理）になっており、契約開始日が
ちょうど今日の場合（cycle0の候補がtodayと等しい）や、過去の契約開始日から計算した
更新日がちょうど今日に一致する場合に、today自身をそのまま返してしまっていたこと。

受理条件を `candidate.isAfter(today)`（todayより後なら受理）に変更し、
ループの停止条件も `!candidate.isAfter(today)` に統一した。これにより
「次回更新日は常にtodayより後」という不変条件が保証される。

## 更新頻度「カスタム」の追加：RenewalIntervalによる月/日の分離

更新頻度に「カスタム」（日・週・か月・年の任意間隔）を追加するにあたり、
既存の `RenewalFrequency` enumに `months: Int` プロパティを持たせる方式は
「カスタム」を表現できない（値が可変のため）ため廃止し、代わりに
`domain/date/RenewalInterval`（`sealed class`、`Months(count)` / `Days(count)`）を
導入した。`RenewalFrequency` は `MONTHLY/QUARTERLY/YEARLY/CUSTOM` の4値のまま
enum自体を肥大化させず、`Subscription` 側に `customIntervalValue: Int?` /
`customIntervalUnit: CustomIntervalUnit?` を追加し、`RenewalInterval.of(frequency,
customIntervalValue, customIntervalUnit)` で実際の計算用インターバルへ変換する
構造にした（要件の「preset frequency / custom interval value / custom interval unit
を分けて保持する」という指示に対応）。

- 月・年単位（`MONTH`→`Months(value)`, `YEAR`→`Months(value*12)`）は既存の
  月末維持ロジック（`RenewalDateCalculator`）をそのまま利用する
- 日・週単位（`DAY`→`Days(value)`, `WEEK`→`Days(value*7)`）は単純な日数加算で計算する
- `AmountConverter` も `RenewalFrequency` ではなく `RenewalInterval` を受け取る形に
  変更した。月額換算は `price / interval.count`（Months）、年額換算は
  `price * 12 / interval.count` とすることで、1/3/12か月のような「12の約数」で
  なくても（例: 5か月ごと）正しい比率で換算できる。日・週単位は1か月=30日・
  1年=365日とみなして概算する

## 短周期カスタムでのリマインド除外：既存のReminderPlannerロジックが無改修で対応

「2日ごと更新で1週間前通知は設定せず前日通知のみ」という要件は、
`ReminderPlanner.upcomingReminders()` が既に持っていた
`.filter { !it.notifyDate.isBefore(today) }`（today以降の通知日のみ残す）
というフィルタで無改修のまま満たされることを確認した。次回更新日は同日計算バグの
修正により常にtodayより後になるため、短い周期では「1週間前」「3日前」の通知日が
today以前（過去）になり自動的に除外され、「前日」だけが生き残る。
`ReminderPlannerTest` にこの挙動を明示するテストを追加した。

## サービスカタログの拡充方針：現状は据え置き、50件超の規模になったらJSON化を検討

現在 `catalog/SubscriptionCatalog` はKotlinコード内の `List<PresetService>`
リテラルとして約25件を管理している。50件・100件規模への拡張を見据えた場合の
考察は以下の通り（今回は追加実装をせず方針確認のみ）。

- 現状の規模（〜30件程度）ではコード内リストのままで十分に見通しが良く、
  型安全（コンパイル時にIDの重複や必須フィールド欠落を検出できる）というメリットが
  JSON化のコストを上回る
- 100件規模になると、1ファイルの見通しの悪さ・差分レビューのしにくさが問題になり
  始めるため、その時点で `assets/catalog/services.json` 等へ切り出し、アプリ起動時に
  パースする方式への移行を検討する価値がある。ただし型安全性を失う代わりに、
  Kotlinの再ビルドなしでカタログ更新ができる利点があるため、将来的にリモート配信
  （サーバーから最新カタログを取得）を検討するタイミングで見直すのが合理的
- どちらの方式でも `PresetService` （id, 表示名, URL, カテゴリ）という
  データ構造自体は変わらないため、移行時の影響範囲は
  `SubscriptionCatalog.services` の生成方法（コードリテラル→JSONパース）に限定され、
  `search()` / `findById()` などの呼び出し側APIは変更不要

## Room Migration v3 → v4：カスタム周期列の追加は非破壊

`customIntervalValue` / `customIntervalUnit` は新規追加のnullable列であり、
既存行（frequencyは常にMONTHLY/QUARTERLY/YEARLYのいずれか）にとって意味のある
値を後から導出する必要が無いため、単純な `ALTER TABLE ADD COLUMN` で
既存データを一切破棄せずに移行できた。v2→v3で行った破壊的Migrationは
「契約開始日という従来存在しなかった情報を安全に補完できなかった」例外的な
ケースであり、今後もMigrationは可能な限り非破壊（ADD COLUMNなど）を基本方針とする。

## 登録・編集画面のスクロール：Column + verticalScroll + imePadding

実機で、入力項目が画面に収まらず縦スクロールもできないため保存ボタンを押せない
不具合が報告された。原因は `SubscriptionEditScreen` のルート `Column` に
スクロール修飾子が一切付いていなかったこと（単純な実装漏れ）。

`LazyColumn` への置き換えではなく `Column + Modifier.verticalScroll()` を選んだ理由:
- フォームの項目数は固定（十数個）で、スクロール仮想化によるメリットが無い
- `LazyColumn`化は各項目を `item { }` で包む必要があり、既存コードへの変更量が
  大きく、デザインを崩すリスクも上がる
- `Column + verticalScroll` は最小差分で確実に修正でき、他画面（一覧のLazyColumn等）
  との一貫性も損なわない

修飾子の順序は `.padding(innerPadding).verticalScroll(rememberScrollState()).imePadding().padding(16.dp)`
とした。`Scaffold` は既定で `WindowInsets.systemBars` を `innerPadding` に含めるため
（`enableEdgeToEdge()` 環境でもナビゲーションバー分は自動的に確保される）、
`navigationBarsPadding()` を別途重ねると二重パディングになるため使用していない。
`imePadding()` を `verticalScroll()` の後に置くことで、キーボード表示時にスクロール
可能領域の下端に追加の余白が生まれ、保存ボタンまでスクロールして到達できるようになる。
保存ボタンの後にも固定の余白（24dp）を追加し、スクロール後もボタンが画面端に
張り付かないようにした。

この修正がないと `SemanticsNodeInteraction.performScrollTo()` が保存ボタンへ
スクロールできず失敗することをテストで確認済み（`SubscriptionEditScreenTest`）。

## カテゴリ・更新頻度チップの1段表示：SingleLineFilterChipRow に共通化

実機で「その他」カテゴリのFilterChipが2段表示になる不具合が報告された。
以下の対策を `ui/common/SingleLineFilterChipRow` という共通コンポーネントにまとめ、
登録・編集画面／一覧画面の絞り込み／サービス選択画面のカテゴリ絞り込みの
3箇所すべてに適用した（重複実装を避け、将来同種のチップを追加する場合も
自動的に対策が効くようにするため）。

- `Modifier.horizontalScroll(rememberScrollState())` を常に使用し、チップの合計幅が
  画面幅を超えても折り返さず横スクロールできるようにする
- チップのラベル `Text` に `maxLines = 1` と `softWrap = false` を明示し、
  何らかの理由で幅が制約された場合でも折り返さず単一行を維持する
  （日本語ラベルはスペースを含まないため、わずかな幅制約でも文字の途中で
  折り返ってしまい、英語の単語区切り折り返しよりも不自然に見える）
- 監査の結果、`ServiceSelectionScreen` のカテゴリ絞り込み行だけ
  `Modifier.horizontalScroll()` が付与されていなかったことが判明した
  （一覧画面・登録編集画面は前回のセッションで既に対応済みだったが、
  この画面は対応漏れだった）。これが実機での2段表示の主要因と考えられる

なお、Robolectricのテキストレイアウトは実機のICUベースの改行処理と完全には
一致せず、テスト環境では極端に幅を狭めても実際の2行折り返しを再現できなかった
（ホストのフォント計測が実機と異なるための既知の制約）。そのため、この修正の
最終的な視覚確認は実機で行う必要がある（docs/TEST_PLAN.md の実機確認チェックリスト）。

## 日付計算：契約開始日を基準にサイクルごと独立計算する（java.time.LocalDate を利用）

- `minSdk = 26`（Android 8.0）とすることで、`java.time.*` をコアライブラリの
  デシュガリングなしでネイティブに利用できる（`java.time` はAPI 26以降で標準搭載）
- `LocalDate` はタイムゾーンを持たないカレンダー上の日付型であり、「更新日」という
  タイムゾーンに依存しない概念と一致する。端末のタイムゾーン変更に伴う更新日のズレを
  そもそも起こさない設計にできる
- ユーザーは「次回更新日」ではなく「契約開始日」を入力し、次回更新日は
  契約開始日と更新頻度から `RenewalDateCalculator` が自動計算する。契約開始日が
  未来の場合は保存をブロックし、画面上にエラーを表示する
- 当初は直前の計算結果に対して `plusMonths()` を繰り返し適用する方式だったが、
  この方式では一度月末補正（例: 2/29 → 2/28）が発生すると、以後の周期でも
  本来の日付（例: 30日）に戻らず、不必要に小さい日に固定され続けてしまう問題があった
  （例: 1/30 起点の毎月更新が 2/28 → 3/28 → 4/28 と固定されてしまい、
  3月は本来30日まであるにもかかわらず28日のままになる）
- そのため `RenewalDateCalculator.renewalDateForCycle()` は毎回「契約開始日」を
  基準に、そのサイクル数（`YearMonth.plusMonths(cycle * frequency.months)`）を
  独立して計算する方式に変更した。契約開始日がその月の最終日であれば「月末契約」と
  みなし、以後すべての周期で対象月の最終日を採用する。そうでなければ契約開始日の
  日付を維持し、日数が足りない月だけ最終日に補正する
- 過去の契約開始日から今日以降で最初の更新日を求める `nextRenewalDate()` は、
  経過月数を概算して大きくジャンプしたのち、1サイクルずつ前進して確定させる方式に
  した。これにより極端に古い契約開始日（例: 数年前）でもループ回数を抑えられる
- 上記の仕様は「1/31起点の毎月更新→2/28→3/31→4/30」「1/30起点→2/28→3/30
  （30日に復帰）」「2/29起点の1年更新を4回繰り返すと2028/2/29に戻る」等の
  ケースをユニットテストで明示的に検証している

## 通知方式：WorkManagerを採用（AlarmManagerではなく）

比較した選択肢:

| 方式 | 精度 | 再起動後の扱い | 権限 |
|---|---|---|---|
| AlarmManager（exact alarm） | 分・秒単位 | 自前でBOOT_COMPLETEDを実装し再設定が必要 | Android 12+で`SCHEDULE_EXACT_ALARM`が必要、ユーザーが無効化可能 |
| WorkManager | 数分〜数時間程度の遅延を許容 | 内部でRoomベースの永続化を行い自動的に再スケジュールされる | 通常の通知権限のみ |

本アプリの通知要件は「更新日の1週間前・3日前・前日」という**日単位の精度**で
十分であり、秒・分単位の正確な時刻は不要と判断した。公式ドキュメントの指針
（正確な時刻が必須な場合はAlarmManager、それ以外の遅延実行が許容できる場合は
WorkManagerを推奨）に従い、WorkManagerを採用する。

実装方針（実装済み）:
- サブスクリプションごとに、ユーザーが選択したリマインドタイミング
  （[ReminderOffset]: 1週間前/3日前/前日、複数選択可・初期値は前日のみ）に対応する
  `OneTimeWorkRequest` を一意な作業名（`reminder_{subscriptionId}_{offset名}`）で
  `enqueueUniqueWork(REPLACE)` を用いてスケジュールする。**更新日当日の通知は
  行わない**（要件により廃止）
- `scheduleReminders()` は呼び出しの都度、対象サブスクリプションのタグ
  (`subscription_{id}`) に紐づく既存Workを全てキャンセルしてから再設定する。
  これにより編集で選択タイミングが変わった場合や、通知をすべて解除した場合でも
  古いWorkが残り続けることがない
- 削除時は `cancelReminders()` でタグ単位に一括キャンセルする
- WorkManager自体のスケジュールは端末再起動・アプリ更新をまたいでも
  永続化されるが、`setInitialDelay` は経過時間（elapsed realtime）ベースであり、
  端末の日付やタイムゾーンを変更しても遅延時間そのものは追従しない。この弱点を
  補うため、`ReconciliationWorker` を日次の `PeriodicWorkRequest`
  （`enqueueUniquePeriodicWork` + `KEEP`）としてアプリ起動時に登録し、
  全サブスクリプションの次回更新日とリマインドを毎日再計算・再スケジュールする
- 更新日当日の通知を廃止したことに伴い、`ReminderWorker` は通知を表示するだけの
  単純な処理になった（Repositoryの更新や次サイクルの再スケジュールは行わない）。
  更新日が過ぎた後の「次回更新日の再計算・リマインド再設定」は、日次の
  `ReconciliationWorker` が一括して担う（`RenewalDateCalculator.nextRenewalDate()`
  を契約開始日から計算し直し、キャッシュされた `nextRenewalDate` と異なれば更新する）。
  最大で1日弱の反映遅延が生じ得るが、当日通知が無くなったため実用上問題ない
- 通知権限（`POST_NOTIFICATIONS`, API 33+）が無い場合、`NotificationHelper` は
  `notify()` を呼ばずに早期リターンする。WorkManager側のスケジュール自体は
  権限の有無に関わらず継続するため、後から権限が許可されれば以後のリマインドは
  正常に表示される
- 通知タップ時の画面遷移は、外部公開を伴う `manifest` の `intent-filter` を
  追加せず、Navigation Composeの `deepLinks` と `NavController.handleDeepLink()`
  をアプリ内部でのみ使う方式にした（`PendingIntent` は常に `MainActivity` を
  明示的に指定するため、OSによるURI解決は不要）

### リマインド種類の拡張しやすさ

`ReminderOffset` はenumに `daysBefore: Int` を持たせるだけの単純な構造にし、
Roomには `Set<ReminderOffset>` をカンマ区切りのenum名文字列として保存する
（`Converters.fromReminderOffsets` / `toReminderOffsets`）。将来オフセットの
種類を増やす場合もenumに定数を1つ追加するだけで済み、テーブルへの列追加は不要。

## 金額の型と換算の丸め方

サブスクリプションの金額は日本円（整数、小数点以下なし）を前提に `Long` で保持する。
将来の複数通貨対応時は、通貨コードと金額を組みにした型へ拡張する想定。

月額・年額換算（`AmountConverter`）で割り算が発生するケース（3か月額→月額、
年額→月額）は端数が出るため、`BigDecimal` + `RoundingMode.HALF_UP` で1円単位に
四捨五入する。`Double` を使わないのは、金額計算で浮動小数点誤差を避けるため。

## Room: 列挙型の永続化

`RenewalFrequency` / `SubscriptionCategory` はRoomの標準サポートにより自動的に文字列
（enum名）として保存される。専用の`TypeConverter`は不要。

## Room Migration v2 → v3：契約開始日追加とカテゴリ整理は破壊的Migrationで対応

「次回更新日」の直接入力から「契約開始日＋更新頻度」による自動計算へ変更するにあたり、
既存の `nextRenewalDate` は更新サイクル上のどこか1点を指す値であり、ユーザーが
実際に契約を開始した日付ではない。これを新しい `contractStartDate` へ単純にコピーすると、
画面に誤った契約開始日を表示することになるため行わない。

本アプリはまだ実運用前（Phase 3、未リリース）であり、既存の登録データは実機での
動作確認用に登録したテストデータのみであることをユーザーに確認したうえで、
`MIGRATION_2_3` は `subscriptions` テーブルを `DROP` して新スキーマで再作成する
（既存データは破棄される）方式を採用した。この方針により、同じタイミングで行った
「クラウド」カテゴリの廃止（`CLOUD` → `OTHER` への統合）も、個別のUPDATE文を
書かずに自然に解消される（テーブルが空になるため、`CLOUD` という文字列を持つ行が
一切残らない。Roomの列挙型変換は未知の文字列に対して例外を投げるため、この方式は
Migration後に古いカテゴリ値でクラッシュするリスクも同時に排除している）。

## カテゴリの見直し：クラウド・ソフトウェア系サービスは「その他」に統合

利用実績・判断のしやすさを踏まえ、カテゴリを「動画・音楽・ゲーム・その他」の4種類に
整理した。iCloud+、Google One、Microsoft 365、Adobe Creative Cloud、Dropbox は
`SubscriptionCatalog` 内で `SubscriptionCategory.OTHER` に変更。単一のリストで
管理しているため、カテゴリの再割り当てもこの1箇所の変更で完結する。

## カテゴリ・更新頻度チップの文字切れ対応

実機確認で、`Row(Modifier.fillMaxWidth())` に並べたFilterChipの合計幅が画面幅を
超える場合、はみ出した分（特に最後の「その他」）が見切れる問題が判明した。
2列配置やドロップダウンよりも、既存の横一列レイアウトと操作感を維持できる
`Modifier.horizontalScroll(rememberScrollState())` を採用し、チップ自体の文字を
縮小せずに済む形で解決した（登録・編集画面の更新頻度／カテゴリ、一覧画面の
更新頻度／カテゴリ絞り込みの全箇所に適用）。

## openWebsite の防御的修正：FLAG_ACTIVITY_NEW_TASK

一覧画面から直接「公式サイトを開く」機能を追加する際のテスト作成中に、
`Context.startActivity()` はActivityではないContext（Application Contextなど）
から呼ばれると `FLAG_ACTIVITY_NEW_TASK` が無いことを理由に
`AndroidRuntimeException` を投げることが判明した。この例外は
`ActivityNotFoundException` の catch では捕捉できず、呼び出し元のContextの種類
次第でクラッシュし得る状態だった。`openWebsite()` の `Intent` に
`FLAG_ACTIVITY_NEW_TASK` を常に付与することで、Activity Context・
Application Contextのどちらから呼ばれても安全に動作するようにした。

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

## サービスカタログの拡充：25件→78件、Kotlin直書きからJSON assetへ移行

カタログが25件からユーザー要望の70〜100件規模へ拡大するにあたり、従来の
`SubscriptionCatalog` オブジェクトへ`List<PresetService>`をKotlinコードとして
直書きする方式を見直した。

- **採用した方式**: `app/src/main/assets/subscription_services.json` に
  `{ id, displayName, url, category }` の配列として一元管理し、
  `catalog/SubscriptionCatalogLoader`（純粋なパース関数）で
  `List<PresetService>` へ変換する。`catalog/SubscriptionCatalog` は
  `@Singleton` のHiltクラスとなり、アプリ起動時（Hiltのシングルトン生成時）に
  一度だけassetsを読み込み、以後はメモリ上のリストを使い回す
- **選んだ理由**:
  - 78件規模になると、Kotlinのコレクションリテラルは1行が長くなり
    差分レビュー・重複チェック・カテゴリ集計が読みづらくなる
  - JSONへ分離することで、将来的にサーバー配信やCIでの自動検証（URL到達性
    チェックなど）へ発展させる余地を残せる（今回はオンライン更新は実装しない。
    後述）
  - サービス1件の情報が「id・表示名・URL・カテゴリ」という単純な4フィールドの
    フラットな構造であり、JSONへ落とし込むコストが小さい
  - 一方でRoomへ複製保存する案は採らなかった。プリセットカタログは
    ユーザーデータではなくアプリに同梱する静的なマスタデータであり、
    Room化すると初回起動時のシードデータ投入・Migration管理という
    不要な複雑さが増えるだけで得るものがないため
- **クラッシュ耐性**: `SubscriptionCatalogLoader.parse()` はJSON全体が壊れていれば
  空リストを返し、個々のエントリが不正（id空・URL がhttps以外・存在しないカテゴリ等）
  でもそのエントリだけを読み飛ばす。カタログの読み込み失敗がアプリ全体の
  クラッシュに繋がらないことを `SubscriptionCatalogLoaderTest` で検証している
- **serviceIdの安定性**: 表示名を変更しても既存の登録データとの対応が壊れないよう、
  `serviceId` は `netflix` / `chocozap` のような安定した英数字IDとした
  （プラン名の改称・価格改定があっても表示名だけをJSON側で更新すればよい）

## カテゴリの整理：VIDEO/MUSIC/GAME/OTHERの4種→7種、Room Migrationは不要と判断

カタログ拡充に伴い、既存の4カテゴリ（動画/音楽/ゲーム/その他）に
AI・書籍・マンガ・仕事・クリエイティブの3つを追加し、計7カテゴリへ整理した
（候補として挙がった「ニュース・学習」「ストレージ・通信」「セキュリティ」は、
該当する追加候補サービスの多くが仕事・クリエイティブやその他に自然に収まる
規模だったため、カテゴリ数を6〜9件に抑える方針のもと独立カテゴリ化しなかった）。

`SubscriptionCategory` enumはRoomの標準enumサポートにより `.name` の文字列
（例: `"VIDEO"`）としてTEXT列に保存されており、専用の `TypeConverter` や
CHECK制約を持たない。そのため今回のように**既存の列挙子を変更・削除せず、
新しい列挙子を追加するだけ**の変更では、SQLスキーマ（列の型・制約）自体は
一切変化しない。既存行に保存済みの `"VIDEO"` `"OTHER"` などの文字列も
そのまま有効な値であり続けるため、Room Databaseのバージョンを上げる
Migrationは不要と判断した（v4のまま）。これは「カテゴリenumを変更する場合は
非破壊Migrationを作成する」という方針とも矛盾しない。破壊はもちろん、
スキーマ変更自体が発生しないため、変更不要な形が最も安全な非破壊Migration
である、という結論に至った。次に既存の列挙子の名称変更や削除を行う場合は、
`ALTER TABLE` こそ不要でも、保存済みの古い値を新しい値へ読み替えるMigrationが
必要になる点に注意する。

## お気に入り機能：Roomではなく DataStore Preferences を採用

サービス選択画面の「お気に入り」（よく使う候補の上位表示）は、ユーザーが
実際に契約登録したサブスクリプション（Room管理）とは異なる別概念であり、
保存するデータも `serviceId` の集合のみという非常に単純な構造である。

- **DataStore Preferencesを選んだ理由**:
  - リレーショナルな検索・結合・大量データが必要な用途ではなく、
    「文字列の集合を1つ、Flowで購読できる形で永続化したい」というだけの
    要件にはRoomは過剰（Entity/Dao/Migrationという構成を新設する労力に対し
    得られるものが少ない）
  - `androidx.datastore:datastore-preferences` は
    `stringSetPreferencesKey` で `Set<String>` をそのまま1キーとして
    扱え、`Flow<Preferences>` でUIへリアクティブに反映できる。既存の
    Room+Flowの設計思想（UIがFlowを購読する）と一貫性がある
  - お気に入りの想定件数は数件〜数十件程度であり、DataStoreの
    「変更のたびにファイル全体を書き直す」という単純な実装でも
    パフォーマンス上の懸念はない
- **保存するのは `serviceId` のみ**: 表示名やURLではなく安定したIDのみを
  保存するため、カタログ側でサービスの表示名・URLが更新されても
  お気に入りの対応関係は壊れない。カタログからサービス自体が削除され、
  存在しない `serviceId` がお気に入りに残った場合も、
  `SubscriptionCatalog.search()` の結果には現れないため、
  `ServiceSelectionViewModel` 側で単純に無視される（例外にもならない）。
  `FavoriteServiceRepositoryTest` / `ServiceSelectionViewModelTest` で
  この安全性を検証している

## サービスロゴ・ブランドアイコンを使用しない判断

サービス選択画面・一覧画面のいずれにおいても、各社の公式ロゴ画像や
ブランドアイコンは表示しない。理由は次の2点。

1. 商標・ブランドガイドライン上の許諾確認が必要であり、初期版の開発スコープ
   （個人開発規模、ロゴ画像の商用利用許諾を都度確認する体制がない）では
   リスクを取り切れない（これは25件規模だった前回セッションからの既定方針を
   踏襲している）
2. お気に入りの星アイコンも同様に、`Icons.Filled.Star` /
   `Icons.Outlined.Star` というMaterial Icons標準の汎用アイコンのみを使い、
   企業ロゴを一切使わない設計にした。カテゴリラベル（文字）とMaterial3の
   標準コンポーネントだけで視覚的な区別・状態表現を完結させている

サービスロゴの追加は [REQUIREMENTS.md](REQUIREMENTS.md) の「将来的な拡張を
想定する機能」に引き続き記載しており、商標確認が取れた段階で再検討する。

## カタログURLの確認方針

70件超のURLを人手で1件ずつ確認するのは大きな作業量になるため、Web検索
エージェントによる並行調査（複数バッチ）＋一部URLの直接フェッチによる
再確認、という2段階の方式を取った。

- 各サービスについて「現在の正式な表示名」「公式URL（原則トップページまたは
  契約管理ページ、日本向けページを優先、アフィリエイト/比較サイト/
  キャンペーン専用URLを除外）」「実際に月額/年額の定額課金プランが存在するか」
  の3点を確認した
- 確認できなかった、あるいは実際には定額課金プランを持たない
  （コイン購入・都度課金が中心の）サービスは追加を見送った
  （例: LINEマンガはコイン購入が中心で flat-rate の読み放題プランが
  確認できなかったため除外。Rakuten TVは単一の看板プランがなく都度レンタルが
  中心のため除外。Deezerは日本国内での提供状況について情報が食い違ったため除外）
- 確認日: **2026年7月12日**（Web検索による確認、一部URLは直接アクセスして
  ページの実在と表示内容を確認）。確認手段の性質上、価格・プラン名は
  今後変動しうる（実際、調査中に「Gemini Advanced」→「Google AI Pro」、
  「Microsoft Copilot Pro」→「Microsoft 365 Premium」のような名称変更が
  判明したケースがあった）。そのため実装時点の情報として記録するにとどめ、
  最終的な正確性はリリース前に一覧を人手で再確認することを推奨する
  （下記「実機で再確認すべき項目」および TEST_PLAN.md 参照）
- 一部のURL（Zoom, GitHub Pro, World of Warcraft, NordVPN,
  X Premiumなど）は、複数の情報源で価格や現在の掲載状況に軽微な食い違いが
  あった、またはBot対策で直接アクセスできなかったため、確信度を「中」として
  記録している。公式URL自体は生きているページであることを確認済み

## サービスカタログのオンライン更新（今回は未実装）

現状はアプリ内の `assets/subscription_services.json` をアプリ本体に同梱する
方式のみで、サーバーから最新のカタログを取得する仕組みは持たない。
そのため、サービスの価格改定・名称変更・新規追加に追従するにはアプリ更新
（ストア配信）が必要になる。

将来的にオンライン更新（例: 起動時にリモートJSONを取得し、取得できない場合は
同梱assetsへフォールバックする方式）を導入する余地はあるが、以下の理由で
今回は見送った。

- キャッシュ戦略・オフライン時のフォールバック・不正なリモートデータへの
  防御（今回のローダーが行っている「壊れたエントリの読み飛ばし」に加えて
  署名検証等も検討が必要）など、検討事項が一気に増える
- 現状のアプリ規模・リリース前段階では、アプリ更新のたびにカタログを
  同梱し直す運用で十分に回る
- `SubscriptionCatalogLoader` を「JSON文字列 → `List<PresetService>`」という
  純粋関数として既に分離しているため、将来的にJSONの取得元をassetsから
  リモートAPIへ差し替える際も、ローダー自体の変更は不要（呼び出し側で
  取得したJSON文字列を渡すだけでよい）という設計上の含みは持たせてある

この方針は [REQUIREMENTS.md](REQUIREMENTS.md) の「将来的な拡張を想定する機能」にも記載した。

## アプリアイコン：既存デザインの発展形を採用

Google Play公開に向けてアプリアイコンを整備するにあたり、3案を比較検討した。

1. **案A（採用）**: 既存のノート型カード＋チェック行のデザインをそのまま活かし、
   右下に循環矢印の小さなバッジを追加した発展形
2. **案B**: 2枚重なるカードで「複数のサブスクを管理する」ことを表現し、右上に
   循環矢印を配置
3. **案C**: チェック行を丸印にし、外周に大きな循環矢印を配置

正方形・円形・角丸四角の3種のランチャーマスクで見え方を比較した結果、案Cは
循環矢印が外周に大きく出るため円形マスクで欠けやすく、小サイズでの視認性に
懸念があった。案Bは2枚のカードの境界が小サイズで潰れやすいと判断した。
案Aは前バージョンからの視覚的連続性を保ちつつ、「メモ・登録項目」と
「更新」という2つの要素を1つのバッジで簡潔に表現できるため採用した。

- 通貨記号・文字・「SubKeeper」のロゴタイプは使用しない（小サイズでの可読性、
  および将来の表示名変更に対する耐性のため）
- 他社サービスのロゴ・商標は使用していない
- Android 13+のテーマアイコン（Material You）に対応する
  `ic_launcher_monochrome.xml` を追加し、`mipmap-anydpi-v26/ic_launcher.xml`
  （および `_round.xml`）に `<monochrome>` 要素を追加した。`minSdk` が26
  （Adaptive Icon対応の最小バージョンと一致）のため、per-density（`mipmap-hdpi`等）
  のレガシーPNGアイコンは不要で、`mipmap-anydpi-v26` のベクター定義のみで
  全対応バージョンをカバーできる

## 広告方針：ホーム画面下部の固定バナー1枠のみ、AdMob SDK導入

本アプリはポートフォリオ・名刺代わりとしても使う想定のため、広告収益より
操作性と信頼感を優先する方針とした。

- **表示形式**: ホーム画面（一覧画面）の `Scaffold` の `bottomBar` に固定した
  アンカー型アダプティブバナー（`AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize`）
  を1画面につき1枠のみ設置。全画面インタースティシャル・起動広告・リワード広告は
  一切使用しない
- **表示範囲**: `HomeBannerAd()` の呼び出し箇所を一覧画面（`SubscriptionListScreen`）
  の1箇所のみに限定することで、登録・編集・サービス選択画面には構造的に
  広告が表示されない（他画面に組み込む余地自体がないため、表示漏れの心配がない）
- **操作性への配慮**: `Scaffold.bottomBar` として配置することで、Material3の
  Scaffoldが自動的にFABの位置をバナー分だけ上に逃がし、`LazyColumn` の
  `innerPadding` にもバナー分の余白が自動的に反映されるため、一覧の最終項目や
  追加ボタンがバナーに隠れることはない。バナーは `Surface`（`tonalElevation`付き）
  で軽く区切り、コンテンツとの誤タップを避けている
- **読み込み失敗時の挙動**: `AdListener.onAdFailedToLoad` を受けて `isFailed` を
  trueにし、Composable全体を非表示にする（`AndroidView` 自体を組成しない）ことで
  大きな空白を残さない
- **ライフサイクル管理**: `AndroidView` の `onRelease` コールバックで
  `AdView.destroy()` を呼び、画面回転・画面離脱時のメモリリークを防ぐ

### AdMob SDK: play-services-ads は 25.4.0 ではなく 23.6.0 を採用

公式クイックスタートで案内されている最新版 `com.google.android.gms:play-services-ads:25.4.0`
を導入したところ、`kspDebugKotlin` が
`Module was compiled with an incompatible version of Kotlin. The binary version of
its metadata is 2.3.0, expected version is 2.1.0` で失敗した。25.4.0は内部で
Kotlin 2.3系でコンパイルされたモジュールを含んでおり、本プロジェクトの
Kotlin 2.1.20ツールチェーンと非互換だった。Compose Compiler PluginやKSPの
バージョンもKotlinバージョンと密結合しているため、プロジェクト全体のKotlin
バージョンを上げるのはリスクが大きいと判断し、代わりにKotlin 2.1系と
互換性のある `23.6.0` へ固定した。将来的にプロジェクトのKotlinバージョンを
上げるタイミングで、play-services-adsも最新版へ追従することを検討する。

### Debug/Releaseの広告ID管理

- **Debug**: 常にGoogleが公式に配布しているテストID
  （App ID: `ca-app-pub-3940256099942544~3347511713`、
  バナー広告ユニットID: `ca-app-pub-3940256099942544/9214589741`）を使用する。
  これらは秘密情報ではなく公式ドキュメントで公開されている値のため、
  `app/build.gradle.kts` に直書きしている
- **Release**: `local.properties`（gitignore対象）または環境変数から
  `ADMOB_APP_ID` / `ADMOB_BANNER_UNIT_ID` を読み込む。両方揃っている場合のみ
  実際の値をmanifestPlaceholders・BuildConfigへ反映し、`BuildConfig.ADS_ENABLED`
  をtrueにする。どちらか一方でも欠けている場合は、
  `AndroidManifest.xml` のmeta-data解決自体は失敗させない（GoogleのテストID
  にフォールバックする）が、`ADS_ENABLED` をfalseにしてアプリ側で広告の
  読み込み・表示を一切行わないようにする。これにより「本番IDが未設定のまま
  Releaseビルドがそもそも失敗する」ことも「テストIDのまま実運用に出てしまう」
  こともない、安全側のデフォルトを実現している
- 広告IDはKotlinコードへ直書きせず、`BuildConfig.ADMOB_BANNER_UNIT_ID` /
  マニフェストの `${admobAppId}` プレースホルダ経由でのみ参照する
- `BuildConfigAdsTest`（`testDebugUnitTest` で実行）で、Debugビルドの
  広告設定が常にGoogle公式テストIDのままであることを回帰テストとして固定している

### MobileAds SDKの初期化

`SubKeeperApplication.onCreate()` 内で、`BuildConfig.ADS_ENABLED` がtrueの場合のみ
`MobileAds.initialize()` を呼び出す。`MobileAds.initialize()` 自体は非同期処理だが、
初回呼び出し時のディスクI/O等でアプリ起動を少しでも遅らせないよう、
`Dispatchers.Default` 上のコルーチンから呼び出す形にした（フォアグラウンドの
起動シーケンスをブロックしない）。

## Release署名: keystore.properties の有無で条件分岐し、実運用鍵は自動生成しない

Release AAB/APKの署名鍵（keystore）は、当方が勝手に生成してGit管理下に
置くようなことは行わないという方針のもと、以下の設計にした。

- `app/build.gradle.kts` はプロジェクトルートの `keystore.properties`
  （`.gitignore`対象）の有無を見て、存在する場合のみ`signingConfigs.release`を
  組み立てて`buildTypes.release`へ適用する
- 存在しない場合、Releaseビルド（`assembleRelease`/`bundleRelease`）は
  **非署名のまま**ビルドが成功する。これにより、鍵が無い状態でもR8/ProGuard
  適用後の動作確認やAABの中身検証はローカルで行えるが、Play Consoleへ
  アップロードするには別途ユーザー自身が[SIGNING_GUIDE.md](SIGNING_GUIDE.md)の
  手順で鍵を作成する必要がある
- 鍵ファイル本体（`.jks`/`.keystore`）・`keystore.properties`は
  いずれも`.gitignore`で除外済み（既存の`.gitignore`に元々含まれていた設定を
  そのまま活用）。`keystore.properties.example`をテンプレートとして用意した

## Release ビルドの縮小設定: minifyEnabled/shrinkResources を有効化

初回セッションから「Release署名・縮小設定は未検証」という既知の残課題として
docs/TEST_PLAN.mdに記載され続けていたが、Google Play公開準備の一環として
今回 `isMinifyEnabled = true` / `isShrinkResources = true` へ変更し、
実際に `bundleRelease` が成功することを確認した。Room・Hilt・DataStore・
WorkManager・Compose・AdMobはいずれも各AARにconsumer ProGuardルールを
同梱しているため、`app/proguard-rules.pro` への追加のkeepルールは
不要だった（今後、リフレクションを使う独自コードを追加する場合は
別途keepルールの検討が必要になる可能性がある）。

## テストのバリアント別整理：Debug専用テストを src/testDebug へ分離

前回のセッションで `testReleaseUnitTest` を実行すると182件中23件が失敗する
ことを確認し、「アプリの不具合ではなく構造的な失敗」と分析したが、
そのままでは「Releaseで実行すべきでないテストがReleaseでも走って失敗し続ける」
状態が残ってしまう。これはCIやリリース判断のたびに「本当に問題ないか」を
毎回目視確認するコストを生むため、**テストの配置自体を整理**し、
Debug専用のテストはそもそもReleaseのテスト対象に含めない構成へ変更した。

### 分類結果

23件の失敗はすべて以下の6クラス（計24件、うち1件は今回の設定では
たまたまReleaseでも成功していた）に集約されることを確認した。

| クラス | 件数 | 失敗理由 | Debug専用である理由 | Releaseでも実行すべきか |
|---|---|---|---|---|
| `BuildConfigAdsTest` | 2 | `ADS_ENABLED`がReleaseではfalseになるため1件が失敗 | Debugが常にGoogle公式テストIDを使うことを保証する、Debug専用の回帰テスト | ×（Release用の等価テストは別途存在しないが、Release側の安全側デフォルトはRELEASE_CHECKLIST.mdのビルド検証で別途確認済み） |
| `AppDatabaseMigrationTest` | 3 | `FileNotFoundException`（スキーマJSONがReleaseのassetsに無い） | `MigrationTestHelper`用のエクスポート済みスキーマは`sourceSets["debug"].assets`にのみ追加している（本番アプリに開発用スキーマファイルを含めないための意図的設計） | △（Migrationロジック自体の正しさはテスト観点として重要だが、Debug/Release共通ロジックであり、テスト実行环境の制約上Debugでのみ検証可能。ロジック自体はdomain層ではなくRoom自体の機能テストのため、Debug実行で品質は担保できる） |
| `SingleLineFilterChipRowTest` | 4 | `RuntimeException: Unable to resolve activity`（Compose UIテスト用のホストActivityが見つからない） | Compose UIテストが依存する`ui-test-manifest`が`debugImplementation`限定 | ×（UIロジック自体はReleaseでも同一だが、テスト実行にDebug専用インフラが必須） |
| `SubscriptionEditScreenTest` | 6 | 同上 | 同上 | × |
| `SubscriptionListScreenTest` | 5 | 同上 | 同上 | × |
| `ServiceSelectionScreenTest` | 4 | 同上 | 同上 | × |

いずれも「テストが検証しているロジック自体」はDebug/Release共通だが、
「そのロジックを検証する手段（Compose UIテストのホストActivity、
Room Migrationテスト用のスキーマアセット、Debug限定の設定値そのものを
検証する回帰テスト）」がReleaseバリアントの構成上そもそも利用できない、
という共通点がある。

### 実施した整理

上記6クラス（計24件）を `app/src/test/java/...` から
`app/src/testDebug/java/...` へ移動した（`git mv`でファイル履歴を維持）。
AGPは`src/test<BuildType>/java`をビルドタイプ固有のユニットテストソースセットとして
標準でサポートしており、追加のGradle設定（`sourceSets{}`定義等）は不要だった。
これにより:

- `testDebugUnitTest`: 引き続き182件全て対象（Debug専用テストも含めて実行される）
- `testReleaseUnitTest`: 158件が対象となり、全件成功する

Room・DataStore・カタログ・ドメインロジック・ViewModel・通知スケジューラ等の
Release/Debug共通ロジックを検証するテスト（158件）は、`src/test/java`の
共有ソースセットに残したままであり、Debug/Release両方で実際に実行・検証される。
これらは「Release品質を担保するテスト」として明確に区別できる。

### 除外したテストで品質が損なわれない理由

除外した24件は、いずれも「UIの見た目・操作性」または「Room Migrationという
Room自体の機能」を検証するものであり、Debug/Releaseでロジックそのものが
変わるわけではない（ビルドタイプによって分岐する実装ではない）。そのため
Debugバリアントで検証できていれば、Releaseバリアントでも同じロジックが
動作することの十分な根拠になる。R8による難読化・縮小の影響（クラス名変更等）は
Compose UIテスト・Room Migrationテストがそもそも検証する対象ではなく、
`assembleRelease`/`bundleRelease`の成功（コンパイル・R8適用・パッケージングの
成否）で別途確認している。
