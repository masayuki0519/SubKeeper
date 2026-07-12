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
