CREATE TABLE tags (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    slug VARCHAR(100) NOT NULL,
    name VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX uk_tags_slug ON tags (slug);

CREATE TABLE content_tags (
    content_id UUID NOT NULL REFERENCES contents (id),
    tag_id UUID NOT NULL REFERENCES tags (id),
    PRIMARY KEY (content_id, tag_id)
);

CREATE INDEX idx_content_tags_tag_id ON content_tags (tag_id);
