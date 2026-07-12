# 認証設計

## 認証方式

- JWT認証
- Google OAuth2 / メールアドレス＋パスワードの2方式を利用
- Spring Securityを利用
- Access Token + Refresh Token方式
- HttpOnly Cookieでトークンを管理
- APIはJWTによる認証を行う

---

# 認証アーキテクチャ

```text
┌──────────────────────────┐
│        Next.js           │
│                          │
│  App Router              │
│  Server Components       │
│  Client Components       │
└──────────────┬───────────┘
               │
               │ HTTPS
               ▼
┌──────────────────────────┐
│      Spring Boot API     │
│                          │
│ Spring Security          │
│ OAuth2 Login             │
│ JWT Authentication       │
│ JWT Filter               │
└──────────────┬───────────┘
               │
               ▼
        Google OAuth2
```

---

# 採用理由

- Googleアカウントによるログインを利用する
- API認証はGoogleトークンではなく自サービスのJWTを利用する
- Googleへの依存を認証時のみとする
- モバイルアプリなど将来的な拡張が容易
- Spring Securityのベストプラクティスに沿った構成

---

# トークン設計

## Access Token

| 項目     | 内容            |
| -------- | --------------- |
| 保存場所 | HttpOnly Cookie |
| 有効期限 | 15分            |
| 用途     | API認証         |

---

## Refresh Token

| 項目           | 内容                                             |
| -------------- | ------------------------------------------------ |
| 保存場所       | HttpOnly Cookie                                  |
| DB保存         | する                                              |
| 有効期限       | 7日                                              |
| 用途           | Access Token再発行                               |
| ローテーション | 再発行の都度、新しいRefresh Tokenを発行し古いものは無効化する |

---

# JWT Payload

```json
{
  "sub": "user_uuid",
  "exp": 9999999999
}
```

※JWTには必要最低限の情報のみ保持する。管理画面は当面実装しない想定のため `role` は持たせない。

---

# 認証フロー

```mermaid
sequenceDiagram

participant User
participant Next as Next.js
participant API as Spring Boot
participant Google

User->>Next: Googleログインボタン押下

Next->>API: GET /oauth2/authorization/google

API->>Google: OAuth認証開始

Google-->>User: Googleログイン画面

User->>Google: ログイン・同意

Google-->>API: Authorization Code

API->>Google: ユーザー情報取得

Google-->>API: email・name・picture

API->>API: ユーザー存在確認

alt 初回ログイン
    API->>API: User作成
end

API->>API: AccessToken生成

API->>API: RefreshToken生成

API->>API: RefreshToken保存

API-->>Next: Set-Cookie<br/>AccessToken<br/>RefreshToken

Next-->>User: ログイン完了
```

---

# メールアドレス認証

## 新規登録フロー

```mermaid
sequenceDiagram

participant User
participant Next as Next.js
participant API as Spring Boot
participant DB

User->>Next: メールアドレス・パスワード・ニックネーム入力

Next->>API: POST /auth/register

API->>DB: メールアドレス重複確認

alt 未登録

API->>API: パスワードをBCryptでハッシュ化

API->>DB: User作成（provider=EMAIL）

API-->>Next: 201 Created

Next-->>User: 登録完了

else 登録済み

API-->>Next: 409 Conflict（EMAIL_ALREADY_EXISTS）

Next-->>User: エラーメッセージ表示

end
```

## ログインフロー

```mermaid
sequenceDiagram

participant User
participant Next as Next.js
participant API as Spring Boot
participant DB

User->>Next: メールアドレス・パスワード入力

Next->>API: POST /auth/login

API->>DB: Userをemailで検索

API->>API: パスワードハッシュを照合

alt 一致

API->>API: AccessToken/RefreshToken生成

API->>DB: RefreshToken保存

API-->>Next: Set-Cookie<br/>AccessToken<br/>RefreshToken

else 不一致

API-->>Next: 401 Unauthorized

end
```

## 備考

- パスワードは BCrypt でハッシュ化して `users.password_hash` に保存する
- `provider` カラムで `GOOGLE` / `EMAIL` を区別する（Googleログインの場合 `password_hash` は null）
- AccessToken/RefreshTokenの発行ロジックはGoogleログインと共通のものを利用する
- パスワードリセット（再設定）機能は今回のスコープ外とする

---

# API認証フロー

```mermaid
sequenceDiagram

participant Browser
participant API

Browser->>API: GET /profile

API->>API: AccessToken取得

API->>API: JWT検証

alt 有効

API-->>Browser: Profile

else 期限切れ

API-->>Browser: 401 Unauthorized

end
```

---

# トークン更新フロー

```mermaid
sequenceDiagram

participant Browser
participant API
participant DB

Browser->>API: POST /auth/refresh

API->>API: RefreshToken取得

API->>DB: RefreshToken照合

alt 有効

API->>API: AccessToken再生成

API->>API: RefreshToken再生成（ローテーション）

API->>DB: 旧RefreshToken無効化・新RefreshToken保存

API-->>Browser: Set-Cookie AccessToken<br/>Set-Cookie RefreshToken

else 無効

API-->>Browser: 401 Unauthorized

end
```

---

# ログアウトフロー

```mermaid
sequenceDiagram

participant Browser
participant API
participant DB

Browser->>API: POST /auth/logout

API->>DB: RefreshToken削除

API-->>Browser: Cookie削除

Browser-->>Browser: ログアウト完了
```

---

# API一覧

| Method | Path                         | 概要                 | 認証          |
| ------ | ---------------------------- | -------------------- | ------------- |
| POST   | /auth/register               | メール新規登録       | 不要          |
| POST   | /auth/login                  | メールログイン       | 不要          |
| GET    | /oauth2/authorization/google | Googleログイン開始   | 不要          |
| POST   | /auth/refresh                | Access Token再発行   | Refresh Token |
| POST   | /auth/logout                 | ログアウト           | 必要          |
| GET    | /me                          | ログインユーザー取得 | 必要          |

---

# Spring Security構成

```text
Spring Security
│
├── SecurityConfig
│
├── JwtAuthenticationFilter
│
├── JwtAuthenticationProvider
│
├── JwtTokenProvider
│
├── OAuth2UserService
│
├── OAuth2AuthenticationSuccessHandler
│
├── OAuth2AuthenticationFailureHandler
│
├── AuthenticationEntryPoint
│
└── AccessDeniedHandler
```

---

# Cookie設定

| 項目     | 値                  |
| -------- | ------------------- |
| HttpOnly | true                |
| Secure   | true（本番環境）    |
| SameSite | Lax（またはStrict） |
| Path     | /                   |

---

# CSRF対策

Access/Refresh TokenをHttpOnly Cookieで送信するため、CSRFトークンによる保護を行う。

| 項目     | 内容                                             |
| -------- | ------------------------------------------------ |
| 発行方法 | `CookieCsrfTokenRepository.withHttpOnlyFalse()`  |
| Cookie名 | XSRF-TOKEN（`httpOnly=false`、JSから読み取り可） |
| 送信方法 | フロントが `X-XSRF-TOKEN` ヘッダーに付与         |
| 対象     | POST / PUT / DELETE などの状態変更リクエスト     |
| 対象外   | GET など副作用のないリクエスト                   |

---

# 認証が必要な画面

- プロフィール
- お気に入り
- ランキング登録
- プレイ履歴

---

# 未ログインでも利用可能な画面

- ホーム
- ゲーム一覧
- ゲーム詳細
- ゲームプレイ
- ランキング閲覧

---

# 認証が必要となる操作

- ランキングへスコア登録
- お気に入り登録
- プロフィール編集

未ログイン時はログインモーダルを表示し、ログイン後に元の操作へ戻る。
