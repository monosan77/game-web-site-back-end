-- ゲームのスコアの上限（これを超えるスコアは登録しない）。ツールはスコアがないため NULL。
-- 値は R__contents.sql で設定する（doc-repo/03-api/api-design.md「不正なスコアへの対策」）
ALTER TABLE contents ADD COLUMN max_score INTEGER;
