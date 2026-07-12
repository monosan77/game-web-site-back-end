# API設計書

## 共通仕様

### Base URL

```
/api/v1
```

---

### 認証方式

- JWT認証
- Access Token（HttpOnly Cookie）
- Refresh Token（HttpOnly Cookie）

---

### レスポンス形式

共通ラッパーは設けず、成功時は各APIのリソースをそのまま返す。成功・失敗の判別はHTTPステータスコードで行う。

#### Success

リソースをそのまま返す（本ドキュメントの各Responseの通り）。

```json
{
  "id": "uuid",
  "title": "2048"
}
```

一覧系のレスポンスはトップレベルを配列にせず、名前付きオブジェクトで返す（後からメタ情報を追加しやすくするため）。

```json
{
  "contents": []
}
```

#### Error

`ErrorResponse`（`errorCode` / `message`）で統一する。

```json
{
  "errorCode": "CONTENT_NOT_FOUND",
  "message": "コンテンツが存在しません。"
}
```

フォームバリデーションは基本的にフロントエンドで行うため、APIでのバリデーションエラーは異常系（不正リクエスト等）としてのみ扱う。フィールド単位のエラー詳細は返さない。

---

### CSRF対策

Access/Refresh TokenをHttpOnly Cookieで送信するため、CSRFトークンによる保護を行う。

- CSRFトークンはCookie（`XSRF-TOKEN`、`httpOnly=false`）として別途発行する
- 状態変更を伴うリクエスト（POST / PUT / DELETE）では `X-XSRF-TOKEN` ヘッダーにトークンを付与する
- GETなど副作用のないリクエストは検証対象外とする

---

# Authentication API

## メールアドレス新規登録

### POST

```
/auth/register
```

認証：不要

### Request

```json
{
  "email": "user@example.com",
  "password": "password123",
  "nickname": "Alice"
}
```

レスポンス

```
201 Created
```

メールアドレスが登録済みの場合は `409 Conflict`（`errorCode: EMAIL_ALREADY_EXISTS`）を返す。

---

## メールアドレスログイン

### POST

```
/auth/login
```

認証：不要

### Request

```json
{
  "email": "user@example.com",
  "password": "password123"
}
```

レスポンス

```json
{
  "accessTokenExpiresAt": "2026-07-05T12:00:00Z"
}
```

---

## Googleログイン開始

### GET

```
/oauth2/authorization/google
```

認証：不要

レスポンス

```
302 Redirect
```

---

## アクセストークン再発行

### POST

```
/auth/refresh
```

認証：Refresh Token

レスポンス

```json
{
  "accessTokenExpiresAt": "2026-07-05T12:00:00Z"
}
```

---

## ログアウト

### POST

```
/auth/logout
```

認証：必要

レスポンス

```
204 No Content
```

---

## ログインユーザー取得

### GET

```
/me
```

認証：必要

レスポンス

```json
{
  "id": "uuid",
  "nickname": "Alice",
  "iconUrl": "...",
  "provider": "GOOGLE"
}
```

---

# Contents API

## コンテンツ一覧取得

### GET

```
/contents
```

認証：不要

### Query Parameters

| 項目      | 型      | 必須 | 説明                       |
| --------- | ------- | ---- | -------------------------- |
| page      | number  | ×    | ページ番号（デフォルト:1） |
| size      | number  | ×    | 取得件数（デフォルト:20）  |
| type      | string  | ×    | `GAME` / `TOOL`            |
| category  | string  | ×    | カテゴリSlug               |
| keyword   | string  | ×    | タイトル検索               |
| sort      | string  | ×    | 並び順                     |
| recommend | boolean | ×    | おすすめのみ取得           |

### sort

| 値      | 説明         |
| ------- | ------------ |
| latest  | 新着順       |
| popular | プレイ回数順 |
| title   | タイトル順   |

---

### リクエスト例

#### ホーム（おすすめ）

```
GET /contents?recommend=true&size=10
```

#### ホーム（人気）

```
GET /contents?sort=popular&size=10
```

#### ホーム（新着）

```
GET /contents?sort=latest&size=10
```

#### ゲーム一覧

```
GET /contents?type=GAME
```

#### ツール一覧

```
GET /contents?type=TOOL
```

#### カテゴリ検索

```
GET /contents?category=puzzle
```

#### カテゴリ人気順

```
GET /contents?category=puzzle&sort=popular
```

#### キーワード検索

```
GET /contents?keyword=2048
```

---

### Response

```json
{
  "contents": [
    {
      "id": "uuid",
      "slug": "2048",
      "type": "GAME",
      "title": "2048",
      "thumbnailUrl": "...",
      "category": {
        "id": "uuid",
        "name": "Puzzle",
        "slug": "puzzle"
      },
      "playCount": 10234,
      "favoriteCount": 853,
      "recommended": true
    }
  ],
  "pagination": {
    "page": 1,
    "size": 20,
    "totalCount": 100,
    "totalPages": 5
  }
}
```

---

## コンテンツ詳細取得

### GET

```
/contents/{slug}
```

認証：不要

レスポンス

```json
{
  "id": "uuid",
  "slug": "2048",
  "type": "GAME",
  "title": "2048",
  "description": "...",
  "thumbnailUrl": "...",
  "playCount": 10234,
  "favoriteCount": 853,
  "category": {
    "id": "uuid",
    "name": "Puzzle",
    "slug": "puzzle"
  },
  "isFavorite": false,
  "myBestScore": null,
  "myRank": null
}
```

`isFavorite` / `myBestScore` / `myRank` はログイン時のみ実値を返す（未ログイン時は `null` 固定）。ゲーム詳細画面の「ベストスコア」「現在順位」表示に使用する。TOP100ランキング一覧には自分の順位を含めない（圏外の場合は表示しない仕様のため）。

---

# Ranking API

## ランキング取得

### GET

```
/contents/{slug}/ranking
```

認証：不要

### Query Parameters

| 項目 | 型     | 説明       |
| ---- | ------ | ---------- |
| page | number | ページ番号 |
| size | number | 取得件数   |

---

### Response

```json
{
  "rankings": [
    {
      "rank": 1,
      "score": 50320,
      "nickname": "Alice",
      "iconUrl": "..."
    }
  ],
  "pagination": {
    "page": 1,
    "size": 100,
    "totalCount": 452,
    "totalPages": 5
  }
}
```

---

## スコア登録

### POST

```
/contents/{slug}/scores
```

認証：必要

### Request

```json
{
  "score": 50230
}
```

### Response

```json
{
  "rank": 8
}
```

---

# Favorite API

## お気に入り一覧取得

### GET

```
/favorites
```

認証：必要

### Query Parameters

| 項目 | 型     | 必須 | 説明                       |
| ---- | ------ | ---- | -------------------------- |
| page | number | ×    | ページ番号（デフォルト:1） |
| size | number | ×    | 取得件数（デフォルト:20）  |

### Response

```json
{
  "favorites": [
    {
      "id": "uuid",
      "slug": "2048",
      "title": "2048",
      "thumbnailUrl": "...",
      "type": "GAME"
    }
  ],
  "pagination": {
    "page": 1,
    "size": 20,
    "totalCount": 12,
    "totalPages": 1
  }
}
```

---

## お気に入り登録

### POST

```
/favorites
```

認証：必要

### Request

```json
{
  "contentId": "uuid"
}
```

レスポンス

```
201 Created
```

---

## お気に入り解除

### DELETE

```
/favorites/{contentId}
```

認証：必要

レスポンス

```
204 No Content
```

---

# Profile API

## プロフィール取得

### GET

```
/profile
```

認証：必要

---

## プロフィール更新

### PUT

```
/profile
```

認証：必要

### Request

```json
{
  "nickname": "Alice"
}
```

レスポンス

```
200 OK
```

---

# Category API

## カテゴリ一覧取得

### GET

```
/categories
```

認証：不要

### Response

```json
{
  "categories": [
    { "id": "uuid", "name": "Puzzle", "slug": "puzzle" }
  ]
}
```

---

# Play History API

## プレイ履歴取得

### GET

```
/history
```

認証：必要

### Query Parameters

| 項目 | 型     | 必須 | 説明                       |
| ---- | ------ | ---- | -------------------------- |
| page | number | ×    | ページ番号（デフォルト:1） |
| size | number | ×    | 取得件数（デフォルト:20）  |

### Response

```json
{
  "history": [
    {
      "content": {
        "id": "uuid",
        "slug": "2048",
        "title": "2048",
        "thumbnailUrl": "..."
      },
      "playedAt": "2026-07-05T12:00:00Z"
    }
  ],
  "pagination": {
    "page": 1,
    "size": 20,
    "totalCount": 34,
    "totalPages": 2
  }
}
```

---

# HTTP Status

| Status                    | 用途           |
| ------------------------- | -------------- |
| 200 OK                    | 取得・更新成功 |
| 201 Created               | 登録成功       |
| 204 No Content            | 削除成功       |
| 400 Bad Request           | 入力値不正     |
| 401 Unauthorized          | 未認証         |
| 403 Forbidden             | 権限なし       |
| 404 Not Found             | データなし     |
| 409 Conflict              | 重複登録       |
| 500 Internal Server Error | サーバーエラー |

---

# データ取得方針

## Server Components（Next.js fetch）

- GET /contents
- GET /contents/{slug}
- GET /categories

---

## Client Components（TanStack Query）

- GET /me
- GET /profile
- GET /favorites
- GET /history
- GET /contents/{slug}/ranking

---

## Mutation（TanStack Query）

- POST /contents/{slug}/scores
- POST /favorites
- DELETE /favorites/{contentId}
- PUT /profile
- POST /auth/logout

Mutation成功後は `invalidateQueries()` により最新データを再取得する。

---

# API設計方針

- REST APIを採用
- リソース指向で設計する
- 一覧取得APIは `/contents` に統一し、Query Parameterで条件を指定する
- 画面ごとではなくリソースごとにAPIを設計する
- 更新頻度の高いデータ（ランキング・プロフィールなど）はクライアントで取得する
- 初回表示に必要なデータはServer Componentsで取得する
- ページングが必要なAPIは `page`・`size` を統一して使用する
- ステータスコードはHTTP標準に従う
