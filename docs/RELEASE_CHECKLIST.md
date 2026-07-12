# Google Play リリースチェックリスト

最終更新日: 2026-07-12
このセッションで実施できたこと／できなかったことを明確に分けて記載する。
「完了」と書かれていない項目はPlay Console上での作業が必要、または
本セッションの環境（実機・Play Consoleアカウントが無い）では検証できなかった項目。

## 1. アプリ本体・ビルド設定

| 項目 | 状態 | 備考 |
|---|---|---|
| applicationId | ✅ `com.subkeeper.app` | 変更なし |
| versionCode / versionName | ✅ `1` / `"1.0"` | 初回リリース想定のまま |
| minSdk | ✅ 26 | Adaptive Icon対応の最小バージョンと一致 |
| compileSdk / targetSdk | ✅ 35 / 35 | Google公式ページ（2026年7月時点の確認）によれば、
  新規アプリ・アプリ更新の現行要件はAPI 35以上であり満たしている。
  **ただし2026年8月31日を境に要件がAPI 36へ引き上げられる可能性を示唆する
  情報もあった**（情報源間で若干の食い違いあり）。実際の申請直前に
  [公式ページ](https://developer.android.com/google/play/requirements/target-sdk)
  を再確認し、必要ならcompileSdk/targetSdkを36へ更新すること |
| 64-bit対応 | ✅ 自動対応 | AGP/Kotlinの標準ビルドで`arm64-v8a`等の64-bit ABIが
  自動的に含まれる。今回追加した`play-services-ads`のネイティブライブラリ
  （`libdatastore_shared_counter.so`等）も標準的にmulti-ABI対応のAARとして
  配布されているため、追加設定は不要と判断 |
| Android App Bundle形式 | ✅ 対応可能 | `./gradlew bundleRelease`で生成（本チェックリスト末尾の結果参照） |
| Play App Signing | ⬜ Play Console上の設定 | 初回アップロード時にPlay App Signingへ
  登録する（推奨・実質必須の運用）。本セッションでは実施不可 |
| debuggable=false（Release） | ✅ | AGPの標準動作でReleaseビルドは自動的に`debuggable=false`になる。
  明示的な`android:debuggable`指定はマニフェストに存在しない |
| minify / shrinkResources | ✅ 有効化 | 詳細は「6. Release設定の内容」参照 |

## 2. ストアアイコン・画像アセット仕様

Google公式情報（2026年7月確認、[出典1](https://support.google.com/googleplay/android-developer/answer/9866151)、
[出典2](https://developer.android.com/distribute/google-play/resources/icon-design-specifications)）に基づく。
**画像そのものの生成は本セッションでは行っていない（仕様のみ確定）。**

| アセット | 仕様 | 備考 |
|---|---|---|
| ストアアイコン | 512×512px、32-bit PNG（アルファ有り可）、1024KB未満 | 2026年3月31日以降、Playストア上のアイコンは
  自動的に角丸30%でレンダリングされる。重要な視覚要素は内側15〜18%の
  余白（セーフゾーン）に収めることが推奨される。今回採用したアイコン案は
  右下バッジが外周寄りのため、512×512書き出し時はバッジ周りに
  ややゆとりを持たせたトリミング・再調整を推奨する |
| Feature Graphic | 1024×500px、JPEGまたは24-bit PNG（アルファ無し） | 必須。掲載・特集枠に使用される |
| スマートフォン用スクリーンショット | 最低2枚（推奨3〜8枚）、JPEGまたは24-bit PNG（アルファ無し）、
  短辺320px以上・長辺3840px以下 | 撮影構成案は「9. スクリーンショット構成案」参照 |
| タブレット用スクリーンショット | 任意 | タブレット最適化UIを別途用意していないため、
  v1では省略を推奨（無理に用意しない） |

## 3. Data safety / プライバシー

| 項目 | 状態 | 参照 |
|---|---|---|
| Data safetyフォーム回答案 | ✅ 下書き完了 | [DATA_SAFETY_DRAFT.md](DATA_SAFETY_DRAFT.md) |
| プライバシーポリシー（日本語） | ✅ 作成済み（提供者名・連絡先は未確定） | [PRIVACY_POLICY_JA.md](PRIVACY_POLICY_JA.md) |
| プライバシーポリシー（英語） | ✅ 作成済み（同上） | [PRIVACY_POLICY_EN.md](PRIVACY_POLICY_EN.md) |
| プライバシーポリシーHTML（公開用） | ✅ 作成済み | [docs/privacy/index.html](privacy/index.html)、
  [docs/privacy/en/index.html](privacy/en/index.html)。GitHub Pages等での
  公開が必要（Web公開されたURLをPlay Consoleへ登録する） |
| Play Console「Data safety」フォームへの実際の入力 | ⬜ | Play Console上でのみ実施可能 |
| Play Console「プライバシーポリシーURL」への登録 | ⬜ | 上記HTMLを公開後、そのURLを登録する |

## 4. コンテンツレーティング・対象年齢

| 項目 | 状態 | 参照 |
|---|---|---|
| IARC質問票への想定回答整理 | ✅ | [CONTENT_RATING_NOTES.md](CONTENT_RATING_NOTES.md) |
| Play Console上での実際の質問票回答 | ⬜ | Play Console上でのみ実施可能 |
| 対象年齢層の申告 | ⬜ | 同上（想定方針はCONTENT_RATING_NOTES.md参照） |

## 5. 広告（AdMob）

| 項目 | 状態 | 備考 |
|---|---|---|
| バナー広告実装 | ✅ | ホーム画面のみ、1画面1枠。詳細はDECISIONS.md参照 |
| Debug/Release広告ID分離 | ✅ | Debug=Google公式テストID固定、Release=未設定時は広告無効化 |
| AdMobアカウントでのアプリ登録・本番ID発行 | ⬜ | [AdMob管理画面](https://admob.google.com/)での作業。
  本番のApp ID/バナー広告ユニットIDが必要（「11. 私が入力すべき情報」参照） |
| Play ConsoleとAdMobアカウントのリンク | ⬜ | Play Console上での作業 |
| EEA/UK/スイス向け非パーソナライズ広告設定 | ⬜ | AdMob管理画面側のリクエスト設定、または
  コード側（`RequestConfiguration`）での対応が必要（DATA_SAFETY_DRAFT.md参照） |
| 「広告を含む」申告 | ⬜ | Play Console上での申告（Data safetyフォームと連動） |

## 6. Release設定の内容（本セッションで実施）

- `app/build.gradle.kts` の `release` ビルドタイプ:
  - `isMinifyEnabled = true`、`isShrinkResources = true` に変更（詳細は後述）
  - 署名設定: `keystore.properties`（gitignore対象）が存在する場合のみ
    `signingConfigs.release` を適用。存在しない場合は署名設定なしでビルドを継続する
    （＝実運用鍵を勝手に生成しない。詳細は [SIGNING_GUIDE.md](SIGNING_GUIDE.md)）
- ProGuard/R8ルール（`app/proguard-rules.pro`）: Room・Hilt・DataStore・WorkManager・
  Compose・AdMobの各ライブラリはconsumer ProGuardルールをAARに同梱しているため、
  追加の`-keep`ルールなしで`bundleRelease`が成功することを確認した
  （結果は「7. ビルド・検証結果」参照）。もし今後、リフレクション等を使う
  独自コードを追加する場合は追加のkeepルールが必要になる可能性がある

## 7. ビルド・検証結果

実行日: 2026-07-12。`keystore.properties` は未作成（署名鍵未作成）のため、
Releaseビルドはすべて**非署名**で生成・検証している。

| コマンド | 結果 | 備考 |
|---|---|---|
| `assembleDebug` | ✅ SUCCESS | |
| `testDebugUnitTest` | ✅ 182 tests, 0 failures | |
| `lintDebug` | ✅ SUCCESS, Error 0 / Warning 67 | |
| `assembleRelease` | ✅ SUCCESS | `isMinifyEnabled=true`/`isShrinkResources=true`で
  Room・Hilt・DataStore・WorkManager・Compose・AdMob各ライブラリのconsumer
  ProGuardルールのみでR8が成功。追加のkeepルールは不要だった |
| `bundleRelease` | ✅ SUCCESS | 生成物・SHA-256は下記参照 |
| `lintRelease` | ✅ SUCCESS | |
| `testReleaseUnitTest` | ⚠️ 182 tests, **23 failures**（すべて構造的な理由による既知の失敗。詳細は次項） | |

### testReleaseUnitTestの23件の失敗について（アプリのバグではない）

失敗はすべて以下の2パターンのいずれかで、**アプリのロジックや今回の変更に
起因する不具合ではない**ことを確認済み。

1. **Compose UIテスト19件**（`SubscriptionEditScreenTest`, `SubscriptionListScreenTest`,
   `ServiceSelectionScreenTest`, `SingleLineFilterChipRowTest`）:
   Compose UIテストが依存する`androidx.compose.ui:ui-test-manifest`・
   `ui-tooling`は`debugImplementation`としてのみ依存宣言されている
   （Releaseへテスト専用ツールを混入させないための標準的なAndroidの作法）。
   そのためReleaseバリアントでは該当クラス自体が存在せず、
   `RoboMonitoringInstrumentation`が初期化に失敗する。これはCompose UIテストを
   Releaseバリアントに対して実行しようとした場合に一般的に発生する既知の制約であり、
   `testDebugUnitTest`側（182件全て成功）が実質的な検証結果として扱われるべきもの
2. **Room Migrationテスト3件**（`AppDatabaseMigrationTest`）: `MigrationTestHelper`が
   参照するエクスポート済みスキーマJSONは、`app/build.gradle.kts`の
   `sourceSets["debug"].assets`にのみ追加している（Robolectricのローカル
   ユニットテストが参照する`mergeDebugAssets`の出力に含めるための、以前からの
   意図的な設計。本番アプリに開発用スキーマファイルを含めないための措置でもある）。
   そのためReleaseバリアントではこのアセットが見つからず失敗する
3. **`BuildConfigAdsTest`1件**: このテストはDebugビルドが常にGoogle公式テストIDを
   使うことを保証する回帰テストとして意図的に書いたもので、Releaseバリアントに
   対して実行すると（Releaseは`ADS_ENABLED=false`、バナーIDもフォールバック値と
   なるため）**期待通り**失敗する。これはテストが正しく機能している証拠であり、
   むしろDebug/Releaseの設定が意図通り分離されていることの確認になっている

上記はいずれも「Releaseバリアント特有のテスト実行環境の制約」または
「バリアント間で意図的に異なる設定を検証するテストの設計上の帰結」であり、
`testDebugUnitTest`の182件全て成功が実質的な品質担保になっている。

### Releaseビルドの内容確認

- `BuildConfig`（Release）: `ADS_ENABLED = false`、
  `ADMOB_BANNER_UNIT_ID` はGoogle公式テストIDへのフォールバック値のまま
  （`local.properties`にAdMob本番IDを設定していないため。設計通りの安全側動作）
- `AndroidManifest`（Release、マージ後）: `com.google.android.gms.ads.APPLICATION_ID`
  はGoogle公式テストApp IDにフォールバックしていることを確認
  （`ca-app-pub-3940256099942544~3347511713`）
- AAB内に `assets/subscription_services.json`（78件のカタログ）が正しく
  含まれていることを確認
- AAB内にRoom用のデバッグ専用スキーマJSON（`schemas/`配下）が**含まれていない**
  ことを確認（debugのみのsourceSetに限定した設計が機能している）
- AAB内に `local.properties`・keystore・パスワードに類する文字列が
  含まれていないことを確認（`unzip -l`でファイル名を全件確認）
- `jarsigner -verify` でAABが非署名であることを確認（`keystore.properties`
  未作成のため、設計通り）

### 生成物

- パス: `C:\Users\user\Desktop\Apps\SubKeeper\app\build\outputs\bundle\release\app-release.aab`
- サイズ: 6,948,902 バイト（約6.63 MiB）
- SHA-256: `3ce6e5b0c228d9badd4c01e4348aac02061f2e147a5c9fd99e3302d2f1a64761`
  （`sha256sum`・`certutil -hashfile`の2ツールで一致を確認）
- 署名状態: **非署名**（Play Consoleへアップロードするには
  [SIGNING_GUIDE.md](SIGNING_GUIDE.md)の手順で署名鍵を作成し、
  `keystore.properties`を配置したうえで再度`bundleRelease`を実行する必要がある）

## 8. Google Play要件確認（Play Console上でしか確認・実施できない項目）

- [ ] **新規個人デベロッパー向けの公開要件（重要・未実施）**: 2023年11月13日以降に
      作成された個人デベロッパーアカウントは、本番公開の前に**クローズドテストで
      最低12人のテスターが14日間連続でオプトインした状態を維持する**必要がある
      （[公式ヘルプ](https://support.google.com/googleplay/android-developer/answer/14151465)）。
      これはPlay Console上でのテスター招待・期間経過を要する作業であり、
      本セッションでは実施できない。**開発者アカウントが新規個人アカウントの
      場合、この12人×14日間のクローズドテストが本番公開までの実質的な
      最短スケジュールを決める最大の律速要因になる**
- [ ] デベロッパーアカウントの本人確認・2段階認証の設定
- [ ] アプリのアクセス権限申告（「アプリのアクセス権」セクション。ログイン不要の
      アプリであることを明記する想定だが、実際の申告はPlay Console上で行う）
- [ ] 通知権限（`POST_NOTIFICATIONS`）の使用目的説明（Play Console上のポリシー宣言）
- [ ] データ削除に関するポリシー宣言（Play Consoleの該当セクション。
      アプリ内個別削除・アプリデータ削除・アンインストールで対応可能である旨を
      DATA_SAFETY_DRAFT.md/プライバシーポリシーの内容と整合させて申告する）
- [ ] テストトラック（内部テスト→クローズドテスト→本番）の運用計画
- [ ] Play Console利用規約・デベロッパー販売/配布契約への同意
- [ ] 連絡先情報（メールアドレス必須、電話番号・住所は該当する場合）の登録

## 9. スクリーンショット構成案（撮影は実機で別途実施）

各画面につき、狙いとなるキャッチコピー案（テキストオーバーレイ用）もあわせて記載。
実際の撮影・オーバーレイ作成は本セッションでは行っていない。

1. **ホーム画面（一覧・サマリー）**
   キャッチコピー案: 「更新日が近い順にひと目でわかる」
   ポイント: 支出サマリーと今月の更新予定、緊急度の色分けが見えるスクロール位置で撮影
2. **サービス選択画面**
   キャッチコピー案: 「78件のサービスから選ぶだけ」
   ポイント: カテゴリチップとお気に入りセクションの両方が写る位置
3. **登録画面**
   キャッチコピー案: 「契約開始日を入れるだけで次回更新日を自動計算」
   ポイント: 次回更新日のプレビュー表示が見える状態
4. **リマインド設定**
   キャッチコピー案: 「1週間前・3日前・前日から選べる通知」
   ポイント: リマインドのチェック行が複数選択された状態
5. **検索・カテゴリ・お気に入り**
   キャッチコピー案: 「よく使うサービスをお気に入りに」
   ポイント: 検索結果とお気に入りセクションが両方写る状態
6. **支出サマリー（ホーム画面の一部を拡大 or 別カット）**
   キャッチコピー案: 「月額・年額をすぐ確認」
   ポイント: 月額換算合計・年額換算合計・今月の更新予定額が見える状態

推奨する掲載順序: 1→3→4→2→5→6（「まず全体像→登録の簡単さ→通知→カタログの
豊富さ→検索性→支出管理」の順でアプリの価値を伝える構成）。

## 10. テストトラック運用方針（案）

1. **内部テスト**: 開発者自身での最終動作確認用
2. **クローズドテスト**: 新規個人アカウントの場合は上記「12人×14日間」要件を
   満たすための必須ステップ。友人・知人等に協力を依頼するか、Google公式の
   テスター募集コミュニティ等の利用を検討する
3. **本番公開**: クローズドテスト要件を満たし、Data safety・コンテンツレーティング・
   ストア掲載情報がすべて確定した後に申請

## 11. 私が入力すべき情報（一覧）

以下は開発者（ユーザー）本人が用意・入力する必要がある値。本セッションでは
ダミー値や推測値を設定していない。

| 項目 | 用途 | 現状 |
|---|---|---|
| プライバシーポリシーの提供者名 | PRIVACY_POLICY_JA/EN.md、docs/privacy/*.html | 未確定（プレースホルダのまま） |
| プライバシーポリシーの問い合わせ用メールアドレス | 同上 | 未確定 |
| Play Consoleデベロッパー連絡先メールアドレス・電話番号 | Play Console申告 | 未取得 |
| AdMob本番 App ID | `local.properties`の`ADMOB_APP_ID`（Releaseビルドで使用） | 未設定（未設定の間は広告が無効化される安全側動作） |
| AdMob本番 バナー広告ユニットID | `local.properties`の`ADMOB_BANNER_UNIT_ID` | 未設定（同上） |
| Releaseビルド用の署名鍵（keystore） | `keystore.properties`が参照する`.jks`/`.keystore`ファイル | 未作成（[SIGNING_GUIDE.md](SIGNING_GUIDE.md)参照。当方では作成しない） |
| プライバシーポリシーの公開先URL | Play Console「ストアの掲載情報」 | HTMLは作成済み、GitHub Pages等への実際の公開は未実施 |
| ストアアイコン（512×512）・Feature Graphic・スクリーンショット画像本体 | Play Consoleアップロード用 | 仕様のみ確定、画像自体は未生成（実機スクリーンショット撮影後に作成） |
