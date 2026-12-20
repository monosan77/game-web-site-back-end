-- 深淵の墓標（slug abyss）専用のテーブル（doc-repo/04-data/ER.md の ABYSS_*、03-api/api-design.md「Abyss API」）

-- 墓標を建てる・拾う冒険者。id は front-end がブラウザで作った UUID（進み具合の中に持つ）。name が NULL なら「名もなき冒険者」
CREATE TABLE abyss_players (
    id UUID PRIMARY KEY,
    name VARCHAR(12),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 墓標。name は建てたときの冒険者の名前を写したもの。loot は遺品（{"gold": 0, "weapons": [...]}）。
-- 拾われると taken_by・taken_by_name・taken_at が入り、has_loot が false になる
CREATE TABLE abyss_graves (
    id UUID PRIMARY KEY,
    player_id UUID NOT NULL REFERENCES abyss_players (id),
    week INT NOT NULL,
    floor INT NOT NULL,
    x INT NOT NULL,
    y INT NOT NULL,
    name VARCHAR(12) NOT NULL,
    message VARCHAR(60) NOT NULL,
    style VARCHAR(20) NOT NULL,
    loot JSONB NOT NULL,
    has_loot BOOLEAN NOT NULL,
    taken_by UUID REFERENCES abyss_players (id),
    taken_by_name VARCHAR(12),
    taken_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_abyss_graves_week_floor ON abyss_graves (week, floor);
CREATE INDEX idx_abyss_graves_player_id ON abyss_graves (player_id);

-- ログインしたユーザーの進み具合（localStorage の pikopla-abyss-v1 と同じ JSON）。退会すると消える
CREATE TABLE abyss_saves (
    user_id UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    data JSONB NOT NULL,
    revision INT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
