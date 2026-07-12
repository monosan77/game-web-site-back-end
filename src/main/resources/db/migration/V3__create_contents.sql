CREATE TABLE contents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    category_id UUID NOT NULL REFERENCES categories (id),
    slug VARCHAR(100) NOT NULL,
    type VARCHAR(10) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(2000),
    thumbnail_url VARCHAR(500),
    play_count INTEGER NOT NULL DEFAULT 0,
    favorite_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX uk_contents_slug ON contents (slug);
CREATE INDEX idx_contents_category_id ON contents (category_id);
CREATE INDEX idx_contents_type ON contents (type);
