-- ゲーム・ツールを公開した日時。空なら下書き（一覧・検索・サイトマップに出さず、URL を直接開いたときだけ見られる）。
-- 値は R__contents.sql で決める（doc-repo/03-api/api-design.md「下書き（限定公開）」）。
-- 今あるものはすべて公開しているため、登録した日時を公開した日時にする
ALTER TABLE contents ADD COLUMN published_at TIMESTAMPTZ;
UPDATE contents SET published_at = created_at;
