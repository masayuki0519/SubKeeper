# Google Play Data safety 回答案

最終更新日: 2026-07-12
確認したGoogle公式情報:
- [Google Play data disclosure (Mobile Ads SDK for Android)](https://developers.google.com/admob/android/privacy/play-data-disclosure)
- [Provide information for Google Play's Data safety section](https://support.google.com/googleplay/android-developer/answer/10787469)
- [Google consent management requirements for serving ads in the EEA, the UK, and Switzerland](https://support.google.com/admob/answer/13554116)

**注意**: この文書は下書きであり、実際のPlay Console入力の最終確認を代替するものではない。
Play Consoleの実際のフォームでしか選べない選択肢・文言があるため、公開前に必ず
Play Console上で内容を再確認すること。特にAdMobのSDKバージョンや設定を変更した場合は
この文書も合わせて見直すこと。

## 1. 前提：2つのデータ源を分けて整理する

SubKeeperのデータの流れには、性質の異なる2つの発生源がある。混同して回答すると
過小申告・過大申告のどちらにもなりうるため、明確に分離する。

| データ源 | 保存場所 | 外部送信 | 備考 |
|---|---|---|---|
| **アプリ本体**（登録したサブスク情報、お気に入り） | 端末内のみ（Room / DataStore Preferences） | なし | アカウント・クラウド同期なし。開発者もこのデータにアクセスできない |
| **Google Mobile Ads SDK（AdMob）** | Google側 | あり（Googleおよびその広告ネットワークパートナー） | バナー広告の配信・計測のために動作する |

## 2. アプリ本体が収集するデータ

**収集なし。**

- サブスクリプションの登録内容（サービス名・金額・契約開始日・更新頻度・メモ・
  カテゴリ・公式サイトURL）は端末内のRoomデータベースにのみ保存され、
  外部（サーバー・開発者・第三者）へ送信されることは一切ない
- お気に入り（`serviceId`の集合）もDataStore Preferencesで端末内のみに保存される
- アカウント登録・ログイン機能自体が存在しないため、メールアドレス・氏名・
  電話番号などの個人情報を入力する画面がそもそもない
- 通知（WorkManager）はすべて端末内でスケジュールされ、外部のプッシュ通知
  サーバー（FCM等）を経由しない
- 位置情報・連絡先・カメラ・マイク・写真等へのアクセス権限は要求していない
  （要求するのは通知権限（`POST_NOTIFICATIONS`）のみ）

## 3. Google Mobile Ads SDK（AdMob）が収集・共有し得るデータ

Google公式の [Data disclosure ページ](https://developers.google.com/admob/android/privacy/play-data-disclosure)
（Mobile Ads SDK for Android）に基づく。SDKバージョン: `com.google.android.gms:play-services-ads:23.6.0`
（採用理由はdocs/DECISIONS.md参照）。

| Play Data safetyのカテゴリ | 具体的なデータ | 収集 | 共有 | 目的（Google公式の表現） |
|---|---|---|---|---|
| デバイスその他のID | 広告ID（advertising ID）、App Set ID、アカウント識別子 | ○ | ○ | 広告・分析・不正防止 |
| おおよその位置情報 | IPアドレスから推定 | ○ | ○ | デバイスのおおよその位置の推定 |
| アプリのアクティビティ | アプリ内操作（起動、タップ、動画視聴等） | ○ | ○ | 広告・分析・不正防止 |
| 診断情報 | パフォーマンス情報（起動時間、ハング率、エネルギー使用量等） | ○ | ○ | 広告・分析・不正防止 |

- **正確な位置情報（GPS等）は収集しない**。IPアドレスに基づく「おおよその位置情報」のみ
- 広告ID（Android Advertising ID）はユーザーが端末設定からリセット・削除できる。
  開発者側でもマニフェスト経由で収集自体を無効化できるが、本アプリでは
  現時点で無効化していない（バナー広告配信に必要なため）
- データはTLSで暗号化して送信される（Google公式ドキュメントの記載）

## 4. Data safetyフォームの回答案（Play Console入力用の下書き）

### データを収集しますか？
**はい**（AdMob SDK経由。アプリ本体は収集しない）

### データを第三者と共有しますか？
**はい**（Google / AdMobの広告ネットワークパートナーと。上記表参照）

### 収集するデータの種類
- [x] 位置情報 → おおよその位置情報のみ（AdMob、IPアドレス由来）
- [ ] 個人情報（氏名・メール等） → 収集しない
- [ ] 金融情報 → 収集しない（サブスク金額はユーザーが端末内に記録するだけで送信されない）
- [ ] 健康・フィットネス → 収集しない
- [ ] メッセージ → 収集しない
- [x] 写真・動画 → 収集しない（念のため確認：SubKeeperはメディアアクセス権限を要求していない）
- [ ] 音声・オーディオファイル → 収集しない
- [ ] ファイルとドキュメント → 収集しない
- [ ] 連絡先 → 収集しない
- [ ] カレンダー → 収集しない
- [x] アプリのアクティビティ → AdMob SDKによるアプリ内操作（広告関連の計測）
- [x] Web閲覧 → 収集しない（外部サイトはIntent.ACTION_VIEWで開くのみで、
      アプリ側はその後の閲覧内容を把握しない）
- [x] アプリの情報とパフォーマンス → AdMob SDKによる診断情報（クラッシュログ、パフォーマンス）
- [x] デバイスその他のID → AdMob SDKによる広告ID・App Set ID

### データはすべて暗号化して送信されますか？
**はい**（AdMob SDKがTLSで送信。アプリ本体は外部送信自体を行わない）

### ユーザーはデータの削除をリクエストできますか？
**はい**。アプリ内データはアプリ内での個別削除・アプリデータ削除・
アンインストールのいずれかで即座に削除できる（詳細はプライバシーポリシー参照）。
AdMob SDKが収集したデータについては、ユーザーは端末の広告ID設定
（設定 > プライバシー > 広告 等、OSバージョンにより名称が異なる）から
リセット・削除の申し出ができる。Googleへの削除申請はGoogleの
[アカウント設定](https://myaccount.google.com/)経由で行う（アプリ側では
制御できない範囲であることを明記する）。

## 5. コンテンツ・広告関連の申告

- **広告を含むアプリですか？** → はい
- **このアプリは広告のみで収益化していますか？** → はい（アプリ内課金・サブスクリプション課金は無し）
- **ターゲット層** → 全年齢向け（特定の年齢層を対象とした設計ではない）。
  ただし広告表示があるため、Content Ratingの申告と合わせて確認する
  （docs/CONTENT_RATING_NOTES.md参照）

## 6. User Messaging Platform（UMP）の導入要否

### 結論（v1時点）: **UMP未導入、EEA/UK/スイス向けには非パーソナライズ広告のみに制限する方針を推奨**

Google公式ページ（[consent management requirements](https://support.google.com/admob/answer/13554116)）
によると：

- 2024年1月16日以降、EEA・UK向けに**パーソナライズ広告**を配信するには、
  TCF（IAB Transparency and Consent Framework）に対応した「Google認定CMP」
  （UMPはその一つ）の導入が必須
- 2024年7月31日以降、スイス向けも同様
- **認定CMPを導入しない場合、パーソナライズ広告の配信対象にならないだけで、
  非パーソナライズ広告／限定広告（プログラマティック限定広告を含む）は
  引き続き配信できる**（利用可能な地域の場合）

本アプリはポートフォリオ用途で広告収益を主目的としておらず、「操作性と信頼感を
優先する」という方針（docs/DECISIONS.md参照）とも合致するため、v1では以下の
方針を推奨する。

- UMP SDKは導入しない（同意画面を作らない）
- 代わりに、AdMobのリクエスト設定で **EEA/UK/スイスからのリクエストに対しては
  非パーソナライズ広告（NPA）のみを要求する** よう設定する
  （`AdRequest.Builder` に `npa=1` 相当のextra、または実装時点のAdMob
  ダッシュボード側の地域別設定機能で対応可能。今回のコード実装では
  地域判定を行っていないため、Play Console公開前にAdMob管理画面側の設定、
  または `RequestConfiguration` によるコード側の対応を追加で検討する必要がある）
- 「同意画面を形だけ自作する」（法的効力のない自前のダイアログ）ことは行わない

### 将来UMPを導入する場合

広告収益を本格的に追求する段階になったら、Google公式の
[UMP SDK](https://developers.google.com/admob/android/privacy/gdpr) を導入し、
EEA/UK/スイスのユーザーに対して適切な同意フォームを表示したうえで
パーソナライズ広告を有効化する、という順序を推奨する。この場合、
プライバシーポリシーの「広告SDKが取得し得る情報」の章も合わせて更新が必要。

## 7. 未確定・要確認事項

- [ ] AdMobのアカウント設定（地域別のパーソナライズ広告制限設定）はPlay Console/AdMob
      管理画面上での作業であり、本セッションでは実施できない
- [ ] 実際のData safetyフォームはPlay Console上のUIでしか最終送信できないため、
      本ドラフトの内容を転記したうえで、フォーム特有の選択肢（プルダウン等）と
      突き合わせて最終確認すること
- [ ] AdMob SDKの将来バージョンアップ時は、Google公式のdata disclosureページの
      内容が変わっていないか都度確認すること
