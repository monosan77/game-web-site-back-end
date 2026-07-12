CREATE TABLE play_histories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users (id),
    content_id UUID NOT NULL REFERENCES contents (id),
    played_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_play_histories_user_id_played_at ON play_histories (user_id, played_at DESC);
