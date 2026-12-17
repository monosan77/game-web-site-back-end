-- ログインせずにランキングに登録した人（ゲスト）。id は front-end がブラウザで作った UUID をそのまま使う
-- （doc-repo/03-api/api-design.md「ゲストのスコア登録」）
CREATE TABLE guests (
    id UUID PRIMARY KEY,
    nickname VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- スコアはユーザーかゲストのどちらか一方のもの
ALTER TABLE scores ALTER COLUMN user_id DROP NOT NULL;
ALTER TABLE scores ADD COLUMN guest_id UUID REFERENCES guests (id);
ALTER TABLE scores ADD CONSTRAINT scores_owner_check CHECK ((user_id IS NULL) <> (guest_id IS NULL));

CREATE INDEX idx_scores_guest_id_content_id ON scores (guest_id, content_id);
