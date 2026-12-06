# バックエンドのテスト

## 実行のしかた

```bash
make test   # compose の app コンテナで ./gradlew test を実行する
```

- クラウド（Claude アプリの Code タブ）では、app のイメージがビルドできないため `make test-host`（ホストの JDK で `./gradlew test`）を使う（doc-repo の 05-workflow/workflow.md）
- DB を使うテストは **Testcontainers** でテスト専用の Postgres（本番と同じ `postgres:17-alpine`）を立てる。開発用 DB（compose の `db`）は使わない
- そのため app コンテナにはホストの Docker ソケットを渡している（`docker-compose.yml`）
- CI では PR ごとに `.github/workflows/test.yml` が動く。main への push では、テストが通ったときだけ `deploy.yml` がデプロイする
  - `test` ジョブ: back-end のテスト
  - `e2e` ジョブ: この back-end を docker compose で起動し、**front-end の main** の E2E（Playwright）を実行する。back-end の変更で画面が壊れていないかを確かめる
- 脆弱性のチェックは `.github/workflows/security.yml`（PR・毎週月曜・手動）。本番のイメージを Trivy でスキャンし、critical・high（修正版のあるもの）があれば失敗にする。デプロイの条件には入れていない（新しい脆弱性はコードを変えなくても見つかるため）
- `e2e` ジョブは front-end の同じ名前のブランチではなく、いつも main を使う。新しいゲーム・ツールは `R__contents.sql` に下書き（`false`）で登録するため、本体がまだ front-end の main になくても通る（下書きは一覧に出ないので E2E の対象にならない）。公開（`true`）にする PR は、front-end の main に本体が入るまで「準備中」で失敗する（本体より先に公開しないことを CI が守らせる）

## テストの種類

| 種類 | 場所 | 内容 |
|---|---|---|
| 単体テスト | `src/test/java/.../security/` など | Spring を起動せず、クラス単体を確かめる |
| API テスト | `src/test/java/.../api/` | Spring Boot を丸ごと起動し、MockMvc で HTTP リクエストを送る |

## API テストの書き方

- `ApiTestBase` を継承する（`test` プロファイル・Testcontainers・MockMvc の設定が入っている）
- DB はテストごとに、ユーザーが操作した結果（users・scores・favorites など）を消してから始まる。ゲーム・ツール（contents）はマイグレーション（`R__contents.sql`）で入るものを使う
- ログインが必要なときは `registerAndLogin("ニックネーム")` で、実際に登録・ログインした Cookie を取得する。`user.auth(post(...))` で Cookie と CSRF トークンを付けられる
- POST・PUT・DELETE には CSRF トークンが必要（`with(csrf())`）。付け忘れると 403 になる
- 設定は `src/test/resources/application-test.yml`

## 注意

- Docker 29 以降は古い API での接続を拒否するため、Testcontainers は 1.21.4 以上が必要（今は Spring Boot 4.2.0 の既定の 2.0.5）。Testcontainers の版は個別に指定しない
- Spring Boot 4 では、テスト用の機能が starter ごとに分かれている。MockMvc は `spring-boot-starter-webmvc-test`（`org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc`）、`csrf()` などは `spring-boot-starter-security-test`
- JSON は Jackson 3（パッケージは `tools.jackson`）。テストでは `JsonMapper` を使う
