# Release署名ガイド

最終更新日: 2026-07-12

このドキュメントは、SubKeeperのRelease AAB/APKに署名するための手順を説明する。
**署名鍵（keystore）は本セッションでは作成していない。** ユーザー自身の環境で
作成し、安全に保管することを前提とした手順になっている。

## 1. 全体の仕組み

`app/build.gradle.kts` は、プロジェクトルートに `keystore.properties` という
ファイルが存在する場合のみ、Releaseビルドへ署名設定を適用する。

- `keystore.properties` が **存在しない場合**: Releaseビルド（`assembleRelease` /
  `bundleRelease`）は**非署名のまま**ビルドが成功する（ローカルでの動作検証・
  ProGuard/R8適用後の挙動確認には使える。Play Consoleへのアップロードや
  実機へのインストールには署名が必要）
- `keystore.properties` が **存在する場合**: そこに書かれた鍵情報を使って
  自動的に署名される

`keystore.properties` および実際の鍵ファイル（`.jks`/`.keystore`）は
`.gitignore` で除外されており、リポジトリにコミットされない。

## 2. 署名鍵（keystore）の新規作成

Android Studio同梱のJDK（JBR）に含まれる `keytool` コマンドを使う。
**この鍵は一度作成したら、原則としてアプリの生涯にわたって使い続ける必要がある**
（Play App Signingを使わない場合、鍵を紛失するとアプリの更新が二度とできなくなる）。

```bash
# Windows PowerShell / Git Bashのどちらでも実行可能
# JAVA_HOMEをAndroid Studio同梱のJBRに設定してから実行する
"C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v ^
  -keystore subkeeper-release.jks ^
  -alias subkeeper ^
  -keyalg RSA -keysize 2048 -validity 10000
```

対話式で以下を尋ねられるので入力する。

- キーストアのパスワード（`storePassword`。忘れないこと。パスワードマネージャー等で厳重に管理する）
- 姓名・組織単位・組織名・都市・都道府県・国コード（Play Consoleの証明書情報に反映される。
  実在の情報を入力することを推奨するが、開発者個人の情報で問題ない）
- 鍵（エイリアス `subkeeper`）のパスワード（`keyPassword`。ストアパスワードと
  同じでも別でも良いが、同じにする場合は空Enterで済ませず明示的に同じ値を入力する）

生成された `subkeeper-release.jks` は、**プロジェクトディレクトリの外**（例:
プロジェクトの1つ上の階層や、専用の安全なフォルダ）に保存することを推奨する。
誤ってGit管理下に置いてコミットしてしまう事故を避けるため。

## 3. keystore.properties の作成

リポジトリ直下の `keystore.properties.example` をコピーして
`keystore.properties` を作成し、実際の値を入力する。

```properties
storeFile=../subkeeper-release.jks
storePassword=（手順2で設定したストアパスワード）
keyAlias=subkeeper
keyPassword=（手順2で設定した鍵パスワード）
```

`storeFile` は `keystore.properties` からの相対パス、またはプロジェクトルート
からの絶対パスのどちらでも指定できる。手順2で「プロジェクトの1つ上の階層」に
保存した場合は `../subkeeper-release.jks` のようになる。

## 4. ビルドの実行

```bash
export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"
./gradlew bundleRelease
```

`keystore.properties` が正しく配置されていれば、生成される
`app/build/outputs/bundle/release/app-release.aab` は署名済みとなる。

## 5. Play App Signingとの関係

Google Playへの初回アップロード時、**Play App Signing**への登録を強く推奨する
（現在はほぼ必須の運用）。Play App Signingを使う場合の流れ:

1. 上記手順で作成した鍵（「アップロード鍵」と呼ばれる）でAABに署名し、
   Play Consoleへアップロードする
2. Google側が別途保持する「アプリ署名鍵」で、Google Play配信用に再署名する
3. 万が一アップロード鍵を紛失・漏洩した場合も、Play Consoleから
   アップロード鍵のリセットをGoogleに申請できる（アプリ署名鍵自体は
   Googleが管理しているため、アプリの更新が完全に不可能になることを防げる）

Play App Signingを使わない場合、上記の手順2で作成した鍵が「アプリ署名鍵」
そのものになり、紛失時のリカバリ手段が無くなる点に注意すること。

## 6. 安全な管理のためのチェックリスト

- [ ] `.jks`/`.keystore` ファイルをGitリポジトリに置かない（`.gitignore`で
      除外済みだが、`git status`で意図せず追跡されていないか都度確認する）
- [ ] `keystore.properties` をGitリポジトリに置かない（同上）
- [ ] ストアパスワード・鍵パスワードをパスワードマネージャー等で安全に保管する
- [ ] 鍵ファイルのバックアップを、リポジトリとは別の安全な場所
      （暗号化されたクラウドストレージ、物理メディア等）に複数保管する
- [ ] チームで開発する場合も、鍵ファイル・パスワードをSlack等の平文チャットで
      共有しない
