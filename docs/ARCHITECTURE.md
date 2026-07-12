# アーキテクチャ

## 全体構成（MVVM）

```
ui/            Compose画面 + ViewModel（画面ごとにUiStateを保持）
  common/      画面横断の表示整形・権限状態・URL起動などの小さなユーティリティ
  list/        一覧画面（検索・絞り込み・サマリー・今月の更新予定を含む）
  edit/        登録・編集画面（カテゴリ・公式サイトURL・「公式サイトを開く」を含む）
  select/      サービス選択画面（カタログ検索・カテゴリ絞り込み・手入力導線）
  navigation/  ルーティングとディープリンク定義
domain/        UIにもRoomにも依存しない純粋ロジック
  date/        更新日計算・リマインド日程計算
  money/       金額換算（月額・年額）
  url/         公式サイトURLの正規化・検証
data/
  model/       ドメインモデル（Subscription, RenewalFrequency, SubscriptionCategory, ReminderOffset）
  local/       Room（Entity, Dao, Database, TypeConverters, Migration）
  repository/  Repositoryインターフェースと実装
catalog/       プリセットサービスカタログ（JSON assetを読み込むローダー含む）、
               お気に入り（DataStore）、画面間の選択結果の橋渡し
notification/  通知の作成・表示・スケジューリング（WorkManager）
di/            Hiltモジュール（Room, DataStore）
```

依存の方向は `ui -> data.repository -> data.local`、`ui -> domain`、
`ui -> notification -> data.repository` のみで、UIやRepositoryがRoomのEntityや
WorkManagerを直接扱わないよう、インターフェース（`SubscriptionRepository` /
`NotificationScheduler`）越しにアクセスする構成にしている。
`data/model/Subscription` というドメインモデルとRoomの `SubscriptionEntity` も
分離している（`toDomain()` / `toEntity()`）。

初期規模に対して過剰な抽象化（UseCase層の追加など）は避け、ViewModelが
RepositoryとNotificationSchedulerを直接呼び出す構成にしている。

## パッケージ構成の意図

- `domain/date/RenewalDateCalculator`, `domain/date/ReminderPlanner`,
  `domain/money/AmountConverter`: いずれもAndroidに依存しない `object`。通常のJUnitだけで
  テストでき、Robolectric等を必要としない
- `data/local/Converters`: `java.time.LocalDate` をRoomのエポック日数(Long)に変換する
  `TypeConverter`。`LocalDate` はタイムゾーンを持たないため、端末のタイムゾーンが
  変わっても更新日の意味がずれない
- `RenewalFrequency` はRoomの標準の列挙型サポートにより追加のTypeConverterなしで
  文字列として永続化される
- `notification/NotificationScheduler`（インターフェース）と
  `WorkManagerNotificationScheduler`（実装）を分離し、ViewModelやWorkerがWorkManagerの
  APIに直接依存しないようにしている

## 日付計算

`minSdk = 26` のため `java.time.LocalDate` をデスシュガリングなしでそのまま利用できる。
ユーザーは「次回更新日」ではなく「契約開始日」を入力し、`RenewalDateCalculator` が
契約開始日と更新頻度から毎回サイクル数を独立して計算する（直前の計算結果を基準に
`plusMonths()` を繰り返し適用しない）ことで、月末契約が以後も月末を維持しつつ、
月末でない契約は元の日付に復帰する仕様を実現している。詳細は
[DECISIONS.md](DECISIONS.md) を参照。

## 通知

WorkManagerを用いて実装している。理由は [DECISIONS.md](DECISIONS.md) を参照。

- `NotificationHelper`: 通知チャンネルの作成、通知の組み立てと表示。権限が無い場合は
  何もせず戻る（クラッシュさせない）
- `ReminderWorker`（HiltWorker）: 1件のリマインド（[ReminderOffset]: 1週間前/3日前/前日の
  いずれか）を表示するだけの単純なWorker。更新日当日の通知は行わないため、
  次回更新日の再計算やRepository更新は行わない
- `ReconciliationWorker`（HiltWorker, 日次PeriodicWork）: 全サブスクリプションの
  次回更新日（`contractStartDate` から再計算）とリマインドを再計算・再スケジュールする。
  端末の日付/タイムゾーン変更や、更新日経過後の次サイクルへの切り替えを一手に担う
- `WorkManagerNotificationScheduler`: サブスクリプションIDごとの一意なタグ
  (`subscription_{id}`) で全リマインドを管理し、`scheduleReminders()` は必ず
  既存分を解除してから、選択中の `reminderOffsets` に基づいて再設定するため、
  編集で通知タイミングを変更しても重複や取りこぼしが起きない
- 通知タップ時の画面遷移は Navigation Compose のディープリンク
  (`subkeeper://subscription_edit?id={id}`) を使い、`MainActivity` が
  `onNewIntent` / 起動時 `Intent` の両方を `NavController.handleDeepLink()` に渡す

## サービスカタログ

- `catalog/PresetService`: プリセット1件を表すデータ（id, 表示名, URL, カテゴリ）
- `assets/subscription_services.json`: プリセット一覧の唯一の管理場所（Single Source of
  Truth）。70件超の規模になったため、Kotlinコードへの直書きではなくJSON1ファイルで
  管理する（詳細は [DECISIONS.md](DECISIONS.md)）
- `catalog/SubscriptionCatalogLoader`: JSON文字列を `List<PresetService>` へ変換する
  純粋なパースロジック。個々のエントリが不正（必須フィールド欠落・不明なカテゴリ・
  https以外のURL）でもそのエントリだけを読み飛ばし、JSON全体が壊れていても例外を
  投げずに空リストを返す
- `catalog/SubscriptionCatalog`: `@Singleton` のHiltクラス。起動時に一度だけ
  `assets/subscription_services.json` を読み込み、以後はメモリ上のリストを使い回す。
  `search(query, category)` で検索・絞り込みを行う
- `catalog/FavoriteServiceRepository`: サービス選択画面の「お気に入り」（よく使う候補の
  上位表示）を管理する。Roomのサブスクリプション登録データとは独立した別概念で、
  `serviceId` の集合をDataStore Preferencesへ保存し `Flow<Set<String>>` で公開する
  （理由は [DECISIONS.md](DECISIONS.md)）
- `catalog/PendingServiceSelection`: サービス選択画面 → 登録画面へ選択結果を橋渡しする
  `@Singleton` の保持クラス。日本語を含む値をNavigation Composeの引数（URLエンコード）に
  載せる複雑さを避けるため、単発の受け渡し専用として導入した。`consume()` で一度読み取ると
  クリアされる
- `domain/url/WebsiteUrlValidator`: ユーザー入力URLを正規化する純粋ロジック。スキーム省略は
  `https://` を補い、`http://` は `https://` に読み替える。ホストを持たない不正な入力は
  `null` を返し、保存をブロックする
- `ui/common/openWebsite()`: `Intent.ACTION_VIEW` を使い外部ブラウザ/対応アプリでURLを開く。
  `ActivityNotFoundException` を捕捉しクラッシュさせない。アプリ内WebViewは使用しない

## テスト方針

- `domain` 層: 純粋なJUnitテスト（Android依存なし）
- `data.local`（DAO・Migration）、`notification`（WorkManagerスケジューラ・Worker・通知表示）、
  `catalog`（JSON読み込み・DataStoreによるお気に入り永続化）:
  Robolectricを用いたローカルユニットテスト（in-memory Room, WorkManagerTestInitHelper,
  MigrationTestHelper, `PreferenceDataStoreFactory.create` によるテスト用DataStore）
- `ui` の ViewModel: `FakeSubscriptionRepository` / `FakeNotificationScheduler`
  （`testutil` パッケージ）に差し替えたユニットテスト。Flowの検証には Turbine を使用。
  `ServiceSelectionViewModel` は `SubscriptionCatalog` / `FavoriteServiceRepository` を
  実インスタンス（Robolectricの実assets・実DataStore）で構成してテストしている
