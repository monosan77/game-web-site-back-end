-- local プロファイル専用の開発用データ（application-local.yml の flyway.locations で読み込む）
-- 内容が変わると、次の起動で1回実行される（Flyway の繰り返し実行マイグレーション）
--
-- 以前は、画面確認用のサンプル（本体のないゲーム・ツール、ページ送り用のサンプルゲーム、ランキング確認用のダミーユーザー）を
-- ここで入れていた。実際のゲーム・ツールがそろったので、開発用 DB に残っているサンプルを片付ける。
-- 何度実行しても同じ結果になる。block-drop・timer-stopwatch は最初ここから入ったが、今は通常のマイグレーションで登録している正式なコンテンツなので消さない。
-- サンプルの slide-puzzle も、2026-12-24 に同じ slug で正式なゲーム（スライドパズル）を作ったので、消す対象から外した（入れたままだと、R__contents.sql で入れた行をここで消してしまう）

CREATE TEMPORARY TABLE sample_contents ON COMMIT DROP AS
SELECT id
FROM contents
WHERE slug IN ('memory-match', 'word-quest', 'countdown')
   OR slug LIKE 'sample-game-%';

CREATE TEMPORARY TABLE sample_users ON COMMIT DROP AS
SELECT id
FROM users
WHERE email LIKE 'seed-player-%@example.local';

DELETE FROM scores WHERE content_id IN (SELECT id FROM sample_contents) OR user_id IN (SELECT id FROM sample_users);
DELETE FROM favorites WHERE content_id IN (SELECT id FROM sample_contents) OR user_id IN (SELECT id FROM sample_users);
DELETE FROM play_histories WHERE content_id IN (SELECT id FROM sample_contents) OR user_id IN (SELECT id FROM sample_users);
DELETE FROM recommended_contents WHERE content_id IN (SELECT id FROM sample_contents);
DELETE FROM content_tags WHERE content_id IN (SELECT id FROM sample_contents);
DELETE FROM refresh_tokens WHERE user_id IN (SELECT id FROM sample_users);
DELETE FROM contents WHERE id IN (SELECT id FROM sample_contents);
DELETE FROM users WHERE id IN (SELECT id FROM sample_users);

-- サンプルにだけ付けていたタグ（どのコンテンツにも付いていないもの）
DELETE FROM tags t
WHERE t.slug IN ('memory', 'reasoning', 'word')
  AND NOT EXISTS (SELECT 1 FROM content_tags ct WHERE ct.tag_id = t.id);
