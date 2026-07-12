CREATE TABLE scores (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users (id),
    content_id UUID NOT NULL REFERENCES contents (id),
    score INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_scores_content_id_score ON scores (content_id, score DESC);
CREATE INDEX idx_scores_user_id_content_id ON scores (user_id, content_id);
