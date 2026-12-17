-- 0点はランキングに載せない（doc-repo/03-api/api-design.md「スコア登録」）。これまでに登録した0点を消す
DELETE FROM scores WHERE score <= 0;
