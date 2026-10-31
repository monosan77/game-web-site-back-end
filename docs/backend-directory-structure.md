# バックエンド ディレクトリ構成設計書

## 概要

本プロジェクトのバックエンドは **Spring Boot** を用いた REST API サーバーとして構築します。

フロントエンド（Next.js）とは完全に分離し、バックエンドは **API の提供** のみを担当します。

設計方針としては、Spring Boot の一般的なレイヤードアーキテクチャ（Controller / Service / Repository）を採用し、責務を明確に分離することで、保守性・拡張性・可読性を高めます。

---

# ディレクトリ構成

```text
src
└── main
    ├── java
    │   └── com.example.backend
    │       ├── config
    │       ├── controller
    │       ├── service
    │       ├── repository
    │       ├── entity
    │       ├── dto
    │       │   ├── ErrorResponse.java
    │       │   ├── request
    │       │   └── response
    │       ├── mapper
    │       ├── security
    │       ├── exception
    │       │   ├── BusinessException.java
    │       │   ├── ErrorCode.java
    │       │   └── GlobalExceptionHandler.java
    │       ├── enums
    │       ├── util
    │       └── BackendApplication.java
    │
    └── resources
        ├── application.yml
        ├── application-local.yml
        ├── application-prod.yml
        └── db
            └── migration
```

---

# ディレクトリ説明

## config

Spring Boot の設定クラスを配置します。

### 主な役割

- Security設定
- CORS設定
- Jackson設定
- Bean定義
- OpenAPI（Swagger）設定

### 例

```text
config
├── SecurityConfig.java
├── CorsConfig.java
├── JwtConfig.java
└── OpenApiConfig.java
```

---

## controller

REST API のエンドポイントを定義します。

### 責務

- HTTPリクエスト受付
- バリデーション
- Service呼び出し
- HTTPレスポンス返却（Response DTOをそのまま返却。エラー時は例外をthrowし`GlobalExceptionHandler`に委譲）

### 責務に含めないもの

- ビジネスロジック
- SQL
- データ加工

### 例

```text
controller
├── AuthController.java
├── ContentController.java
├── RankingController.java
├── FavoriteController.java
├── ProfileController.java
└── HistoryController.java
```

---

## service

アプリケーションのビジネスロジックを実装します。

### 責務

- ユースケース実装
- Repository呼び出し
- Mapperを介したEntity⇔DTO変換の呼び出し

### 責務に含めないもの

- Entity⇔DTOの変換ロジック自体（Mapperへ委譲する）

### 例

```text
service
├── AuthService.java
├── ContentService.java
├── RankingService.java
├── FavoriteService.java
├── ProfileService.java
└── HistoryService.java
```

---

## repository

データベースアクセスを担当します。

Spring Data JPA を利用し、DBとのやり取りを行います。

### 責務

- CRUD
- SQL発行
- Entity取得

### 例

```text
repository
├── UserRepository.java
├── ContentRepository.java
├── RankingRepository.java
├── FavoriteRepository.java
├── HistoryRepository.java
└── RefreshTokenRepository.java
```

---

## entity

データベーステーブルと1対1に対応するEntityを配置します。

### 責務

- テーブル定義
- JPAマッピング
- リレーション定義

### 例

```text
entity
├── User.java
├── Content.java
├── Category.java
├── Favorite.java
├── Score.java
├── PlayHistory.java
└── RefreshToken.java
```

---

## dto

APIで利用するデータ転送オブジェクトを管理します。

Entityを直接返却せず、DTOを介してフロントエンドへレスポンスを返します。

### ErrorResponse.java

成功時は各Controllerが該当のResponse DTOをそのまま返す（共通ラッパーは設けない）。エラー時のみ`dto/ErrorResponse.java`（`errorCode` / `message`）に統一し、`GlobalExceptionHandler`が返却する。フォームバリデーションはフロントエンド側で行う想定のため、APIのバリデーションエラーはフィールド単位の詳細を持たせない。

```java
public record ErrorResponse(String errorCode, String message) {
}
```

### request

APIのリクエストモデルです。

```text
request
├── LoginRequest.java
├── ScoreRequest.java
└── ProfileUpdateRequest.java
```

### response

APIレスポンスモデルです。

```text
response
├── UserResponse.java
├── ContentResponse.java
├── RankingResponse.java
└── ProfileResponse.java
```

---

## mapper

Entity⇔DTOの変換ロジックを集約するパッケージです。**MapStruct** を採用し、アノテーションプロセッサによって実装クラスを自動生成します。

### 責務

- Entity → Response DTO変換
- Request DTO → Entity変換

### 規約

- `@Mapper(componentModel = "spring")` を付与し、Spring Bean として Service へ注入する
- 変換以外のロジック（計算・分岐など）を持たせない

### 例

```text
mapper
├── UserMapper.java
├── ContentMapper.java
└── RankingMapper.java
```

---

## security

認証・認可に関する実装を配置します。

本プロジェクトでは JWT Authentication を採用します。

### 役割

- JWT生成
- JWT検証
- Authentication Filter
- UserDetailsService

### 例

```text
security
├── JwtProvider.java
├── JwtAuthenticationFilter.java
├── CustomUserDetailsService.java
└── OAuth2SuccessHandler.java
```

---

## exception

例外処理を管理します。

### 役割

- 共通例外
- エラーコード定義
- Global Exception Handler（`ErrorResponse`形式でエラーを返却）

### 例

```text
exception
├── BusinessException.java
├── ErrorCode.java
└── GlobalExceptionHandler.java
```

---

## enums

複数レイヤー（Entity / DTO / Service）から参照される列挙型を集約するパッケージです。Entity直下に混在させず、ここに一元管理します。

`Category`はEntity（`entity/Category.java`、DB上も独立テーブル）のため、ここには含めません。

### 例

```text
enums
├── ContentType.java
└── PlayStatus.java
```

---

## util

プロジェクト全体で利用する共通ユーティリティです。

### 特徴

- 副作用を持たない
- 純粋関数
- 共通計算処理

### 例

```text
util
├── DateUtil.java
├── ScoreCalculator.java
└── StringUtil.java
```

---

# resources

アプリケーション設定ファイルを管理します。

---

## application.yml

共通設定

---

## application-local.yml

ローカル・Docker開発環境設定（`docker-compose.yml` の `SPRING_PROFILES_ACTIVE=local` と対応）

---

## application-prod.yml

本番環境設定

---

## db/migration

Flyway によるマイグレーションファイルを配置します。テーブルの形（スキーマ）と、ゲーム・ツールのデータで置き方を分けています。

- **スキーマの変更**: バージョン付きのマイグレーション（`V<番号>__*.sql`）。適用済みのファイルは書き換えず、変更は新しい番号のファイルで行います。**次の番号は V60 から**（下記の整理で、開発用 DB は V59 まで適用済みのため）
- **ゲーム・ツールのデータ**（登録・説明・遊び方・サムネイル・タグ）: 繰り返し実行マイグレーション `R__contents.sql` に「今の正しい内容」を書きます。足す・直すときはこのファイルを書き換えます（中身が変わると次の起動で1回実行されます）。行を消すときは DELETE を書き足します

以前はゲーム・ツールのデータも V12〜V59 のマイグレーションで1件ずつ足していましたが、本番公開前の 2026-10-31 に `R__contents.sql` にまとめて消しました。開発用 DB には消したファイルの適用記録が残るので、`application-local.yml` で `ignore-migration-patterns: "*:missing"` を指定しています（本番は空の DB から始めるため不要）。

開発用のデータは `db/seed/local/`（local プロファイルのときだけ読み込む）に置きます。

```text
db
├── migration
│   ├── V1__create_users.sql
│   ├── ...
│   ├── V11__create_tags.sql
│   ├── V22__add_how_to_play_to_contents.sql
│   └── R__contents.sql
└── seed
    └── local
        └── R__seed_local_contents.sql
```

---

# レイヤー構成

```text
Controller
      │
      ▼
Service ──▶ Mapper
      │
      ▼
Repository
      │
      ▼
PostgreSQL
```

---

# レイヤー責務

|レイヤー|責務|
|---------|----|
|Controller|HTTPリクエスト・レスポンス|
|Service|ビジネスロジック|
|Repository|データベースアクセス|
|Entity|テーブル定義|
|DTO|APIデータ転送・エラーレスポンス形式（ErrorResponse）|
|Mapper|Entity⇔DTO変換（MapStruct）|
|Security|認証・認可|
|Config|Spring設定|
|Exception|例外処理|
|Enums|共通列挙型定義|
|Util|共通ユーティリティ|

---

# 設計方針

- Controllerにはビジネスロジックを書かない
- Serviceにユースケースを集約する
- RepositoryはDBアクセスのみ担当する
- EntityをAPIレスポンスとして返却しない
- DTOを介してフロントエンドとデータを受け渡す
- Entity⇔DTOの変換ロジックはMapper層（MapStruct）に集約し、Serviceを肥大化させない
- 成功時のレスポンスは共通ラッパーを設けず、各Response DTOをそのまま返す
- エラー時のレスポンスのみ`ErrorResponse`で統一フォーマットとする
- 複数レイヤーで参照する列挙型はEntity等に分散させず`enums`パッケージへ集約する
- 認証・認可はSecurity層へ集約する
- 共通処理はUtilへ集約する
- Spring Bootの標準構成に沿うことで、学習コストと保守性を両立する
