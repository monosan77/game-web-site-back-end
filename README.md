# ピコプラ（back-end）

ブラウザだけで遊べるミニゲームと、日常で使える便利ツールを集めたサイト **ピコプラ** の back-end（API サーバー）です。
ゲーム・ツールの情報、ランキング、ログイン、お気に入りなどを API で提供します。

- サイト: https://pikopla.com （2026年12月に PlayHub から改名）
- front-end（Next.js）: [monosan77/game-web-site-front-end](https://github.com/monosan77/game-web-site-front-end)

<img src="https://raw.githubusercontent.com/monosan77/game-web-site-front-end/main/docs/images/list-pc.png" width="640" alt="ピコプラのゲーム・ツールの一覧">

## 主な機能（API）

| 機能 | 内容 |
| --- | --- |
| ゲーム・ツール | 一覧・詳細・キーワード検索・カテゴリとタグでの絞り込み・新着／人気／名前順・おすすめ |
| スコアとランキング | スコアの登録（ログインしないゲストも名前を入れて登録できる）、ゲームごとのランキング、自分の順位、プレイの回数と履歴 |
| アカウント | メールアドレスか Google アカウントで登録・ログイン、プロフィールの編集、退会 |
| お気に入り | 追加・解除・一覧 |

API はすべて `/api/v1/*` です。ブラウザからは front-end を通して呼ばれます。

## 技術

| 分野 | 使っているもの |
| --- | --- |
| フレームワーク | Spring Boot 4・Java 21 |
| DB | PostgreSQL 17・Spring Data JPA・Flyway（マイグレーション） |
| 認証 | Spring Security・OAuth2 Client（Google）・JWT（jjwt） |
| その他 | MapStruct・Caffeine（試行回数の数え上げ）・Bean Validation |
| テスト | JUnit 5・MockMvc・Testcontainers（テストごとに本番と同じ Postgres を立てる） |
| 本番 | Docker・AWS ECS Fargate・RDS・CloudFront |
| CI/CD | GitHub Actions（テスト・E2E・脆弱性の検査・デプロイ）・Dependabot |

## 全体の構成

```mermaid
flowchart LR
  user[ブラウザ] -->|HTTPS| cf[CloudFront]
  cf --> alb[内部 ALB]
  alb --> fe[front-end<br>Next.js / ECS]
  fe -->|/api/v1/*| be[back-end<br>Spring Boot / ECS]
  be --> db[(PostgreSQL<br>RDS)]
```

- back-end はインターネットから直接つながらない。CloudFront と front-end を通ってきたリクエストだけを受け付ける
- DB も外から直接つながらず、back-end からだけ使える
- インフラは Terraform で管理している（別リポジトリ・非公開）

## 工夫したところ

**認証**
- アクセストークンとリフレッシュトークンを HttpOnly Cookie に入れる。JavaScript から読めないので、トークンを盗まれにくい
- Cookie を使うため、CSRF トークンで、ほかのサイトからの勝手な送信を防ぐ
- ログイン・登録の試行回数を制限する。同じ IP アドレスからの回数と、同じメールアドレスでの失敗の回数を数え、総当たりを防ぐ

**スコアの不正対策**
- スコアはブラウザで計算されるので、手軽な不正を防ぐ仕組みを入れている
  - ゲームごとに、ありえないスコアの上限を決め、それを超えるものは登録しない
  - 同じ人のスコアの送信の回数を制限する（ゲストは、ゲストの ID ごとと IP アドレスごとに数える）
  - 怪しいスコア（上限に近い・今の1位を大きく超える）はログに残し、Slack に通知する

**ゲームの追加と公開**
- ゲーム・ツールのデータは、1つの SQL ファイル（[R__contents.sql](src/main/resources/db/migration/R__contents.sql)）に「今の正しい内容」として書く。中身が変わると、次の起動で本番にも反映される
- 新しいゲームは「下書き」で登録し、一覧に出さずに本番で確かめてから公開する。公開するとき、試しに登録したスコアとプレイ回数は自動で消える

**テストと運用**
- API のテストは、Spring Boot を丸ごと起動し、実際の Postgres（Testcontainers）を相手に、登録・ログインから実際に通して確かめる
- PR ごとに、この back-end を起動して front-end の E2E テストも流し、画面が壊れていないかを確かめる
- main にマージすると、テストが通ったときだけ自動でデプロイする（GitHub Actions から AWS へは、アクセスキーを使わない OIDC でつなぐ）
- ライブラリと本番のイメージの脆弱性を、PR ごとと毎週 Trivy で検査する
- エラーが増えた・DB の容量が減ったなどを CloudWatch で見張り、Slack に通知する

## 開発の始め方

必要なもの: Docker（JDK は要りません。コンテナの中でビルドします）

```bash
make up      # back-end（http://localhost:8080）と Postgres を起動する
make logs    # ログを見る
make test    # テスト
make down    # 止める（DB のデータは残る）
```

`make help` でほかのコマンドも見られます。Google でのログインを試すときは、`.env.example` を `.env` にコピーして、Google の OAuth クライアントを設定します（なくても、メールアドレスでのログインは使えます）。

画面は front-end を起動して確かめます（[front-end の README](https://github.com/monosan77/game-web-site-front-end#開発の始め方)）。

## ドキュメント

| ファイル | 内容 |
| --- | --- |
| [docs/backend-directory-structure.md](docs/backend-directory-structure.md) | ディレクトリとレイヤーの構成 |
| [docs/backend-testing.md](docs/backend-testing.md) | テストの実行と書き方・CI |
| [AGENTS.md](AGENTS.md) | AI エージェント（Claude Code など）向けの作業の決まり |

API・認証・データモデルなど、front-end と共有する設計は別のリポジトリ（非公開）にまとめています。
