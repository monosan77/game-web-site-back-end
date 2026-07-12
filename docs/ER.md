```mermaid
erDiagram

    USERS {
        uuid id PK
        string email
        string password_hash
        string provider
        string nickname
        string icon_url
        string bio
        datetime created_at
        datetime updated_at
    }

    CATEGORIES {
        uuid id PK
        string slug
        string name
        string description
        datetime created_at
        datetime updated_at
    }

    CONTENTS {
        uuid id PK
        uuid category_id FK
        string slug
        string type
        string title
        string description
        string thumbnail_url
        int play_count
        int favorite_count
        datetime created_at
        datetime updated_at
    }

    FAVORITES {
        uuid id PK
        uuid user_id FK
        uuid content_id FK
        datetime created_at
    }

    REFRESH_TOKENS {
        uuid id PK
        uuid user_id FK
        string token_hash
        datetime expires_at
        datetime created_at
    }

    SCORES {
        uuid id PK
        uuid user_id FK
        uuid content_id FK
        int score
        datetime created_at
    }

    PLAY_HISTORIES {
        uuid id PK
        uuid user_id FK
        uuid content_id FK
        datetime played_at
    }

    RECOMMENDED_CONTENTS {
        uuid id PK
        uuid content_id FK
        int priority
        datetime start_at
        datetime end_at
        datetime created_at
    }

    USERS ||--o{ FAVORITES : has
    USERS ||--o{ SCORES : records
    USERS ||--o{ PLAY_HISTORIES : plays
    USERS ||--o{ REFRESH_TOKENS : issues

    CATEGORIES ||--o{ CONTENTS : categorizes

    CONTENTS ||--o{ FAVORITES : favorited
    CONTENTS ||--o{ SCORES : ranked
    CONTENTS ||--o{ PLAY_HISTORIES : played
    CONTENTS ||--o{ RECOMMENDED_CONTENTS : featured
```

## 補足

- `FAVORITES` は `(user_id, content_id)` に複合ユニーク制約を設定し、同一ユーザー・同一コンテンツの重複登録を防止する。
- `REFRESH_TOKENS` は `token_hash` にユニーク制約を設定する。ログアウト時・再ログイン時に該当レコードを削除/更新する。
