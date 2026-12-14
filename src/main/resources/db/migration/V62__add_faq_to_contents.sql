-- ゲーム・ツールの「よくある質問」（[{"question": "…", "answer": "…"}] の JSON の配列）。空なら詳細画面に出さない。
-- 値は R__contents.sql で決める（doc-repo/04-data/ER.md・03-api/api-design.md「コンテンツ詳細取得」）
ALTER TABLE contents ADD COLUMN faq JSONB;
