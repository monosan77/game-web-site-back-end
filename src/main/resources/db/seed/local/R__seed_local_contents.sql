-- local プロファイル専用の開発用データ（application-local.yml の flyway.locations で読み込む）
-- 繰り返し実行されても重複しないよう、既存データがある場合はスキップする
-- サムネイルは front-end の public/images/home 配下の画像を参照する

INSERT INTO contents (category_id, slug, type, title, description, thumbnail_url, play_count, favorite_count, created_at, updated_at)
SELECT c.id, v.slug, v.type, v.title, v.description, v.thumbnail_url, v.play_count, v.favorite_count, v.created_at, v.created_at
FROM (VALUES
    ('puzzle', 'memory-match', 'GAME', 'メモリーマッチ', 'カードをめくってペアを揃えよう。記憶力が試される定番パズル。', '/images/home/thumb-memory-match.png', 1520, 210, now() - interval '2 days'),
    ('puzzle', 'slide-puzzle', 'GAME', 'スライドパズル', 'タイルをスライドさせて絵を完成させよう。', '/images/home/thumb-slide-puzzle.png', 980, 120, now() - interval '5 days'),
    ('puzzle', 'word-quest', 'GAME', 'ワードクエスト', '隠された単語を推理して当てるワードパズル。', '/images/home/thumb-word-quest.png', 2400, 330, now() - interval '30 days'),
    ('action', 'block-drop', 'GAME', 'ブロックドロップ', '落ちてくるブロックを並べてラインを消そう。', '/images/home/thumb-block-drop.png', 3100, 410, now() - interval '60 days'),
    ('tool', 'timer-stopwatch', 'TOOL', 'タイマー&ストップウォッチ', 'シンプルで使いやすいタイマー・ストップウォッチツール。', '/images/home/thumb-tool-timer.png', 800, 95, now() - interval '3 days'),
    ('tool', 'countdown', 'TOOL', 'カウントダウン', 'イベントまでの残り時間を表示するツール。', NULL, 150, 12, now() - interval '20 days')
) AS v (category_slug, slug, type, title, description, thumbnail_url, play_count, favorite_count, created_at)
JOIN categories c ON c.slug = v.category_slug
ON CONFLICT (slug) DO NOTHING;

INSERT INTO recommended_contents (content_id, priority, start_at)
SELECT ct.id, v.priority, now() - interval '1 day'
FROM (VALUES
    ('memory-match', 1),
    ('word-quest', 2),
    ('block-drop', 3)
) AS v (slug, priority)
JOIN contents ct ON ct.slug = v.slug
WHERE NOT EXISTS (
    SELECT 1 FROM recommended_contents rc WHERE rc.content_id = ct.id
);

INSERT INTO tags (slug, name) VALUES
    ('memory', '記憶力'),
    ('reasoning', '推理'),
    ('beginner', '初心者向け'),
    ('word', '言葉'),
    ('reflex', '反射神経')
ON CONFLICT (slug) DO NOTHING;

INSERT INTO content_tags (content_id, tag_id)
SELECT ct.id, t.id
FROM (VALUES
    ('memory-match', 'memory'),
    ('memory-match', 'beginner'),
    ('slide-puzzle', 'reasoning'),
    ('word-quest', 'word'),
    ('word-quest', 'reasoning'),
    ('block-drop', 'reflex')
) AS v (content_slug, tag_slug)
JOIN contents ct ON ct.slug = v.content_slug
JOIN tags t ON t.slug = v.tag_slug
ON CONFLICT DO NOTHING;

-- ランキング表示確認用のユーザーとスコア（memory-match のみ。他のゲームはスコアなしの状態を確認する）
INSERT INTO users (email, provider, nickname)
SELECT 'seed-player-' || lpad(n::text, 2, '0') || '@example.local', 'EMAIL', 'player_' || lpad(n::text, 2, '0')
FROM generate_series(1, 12) AS n
ON CONFLICT (email) DO NOTHING;

INSERT INTO scores (user_id, content_id, score)
SELECT u.id, ct.id, 20000 - (row_number() OVER (ORDER BY u.email))::int * 1234
FROM users u
JOIN contents ct ON ct.slug = 'memory-match'
WHERE u.email LIKE 'seed-player-%@example.local'
  AND NOT EXISTS (
      SELECT 1 FROM scores s WHERE s.user_id = u.id AND s.content_id = ct.id
  );

-- 一覧画面のページ送り確認用のゲーム（公開日を古くして HOME の新着には出さない）
INSERT INTO contents (category_id, slug, type, title, description, thumbnail_url, play_count, favorite_count, created_at, updated_at)
SELECT c.id,
       'sample-game-' || lpad(n::text, 2, '0'),
       'GAME',
       'サンプルゲーム ' || lpad(n::text, 2, '0'),
       'ページ送り確認用のサンプルゲームです。',
       NULL,
       n * 37,
       n * 3,
       now() - (90 + n) * interval '1 day',
       now() - (90 + n) * interval '1 day'
FROM generate_series(1, 24) AS n
JOIN categories c ON c.slug = CASE WHEN n % 2 = 0 THEN 'puzzle' ELSE 'action' END
ON CONFLICT (slug) DO NOTHING;
