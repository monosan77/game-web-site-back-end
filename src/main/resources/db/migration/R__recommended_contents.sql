-- おすすめのゲーム・ツール（ホームのバナーと「おすすめゲーム」）の「今の正しい内容」。
-- Flyway の繰り返し実行マイグレーション: このファイルの中身が変わると、次の起動で1回実行される（本番も同じ）。
-- R__contents.sql のあとに実行される（ファイル名の順）ため、ここに書く slug は contents に登録済みであること。
--
-- おすすめを変えるときは、このファイルの VALUES を書き換える（実行のたびに全件を入れ直す）。
-- ・ホームでは、priority のいちばん高いものがバナー（大きい表示）に、続く4件が「おすすめゲーム」に並ぶ
-- ・start_at / end_at で期間を区切ることもできる（今は期限なし）

DELETE FROM recommended_contents;

INSERT INTO recommended_contents (content_id, priority, start_at)
SELECT c.id, v.priority, TIMESTAMPTZ '2026-12-01 00:00:00+09'
FROM (VALUES
    -- バナー向き（かわいい絵で目立ち、気軽に遊べる）
    ('marutto-merge', 50),
    -- オリジナルの大作（ホームのヒーローにも出している）
    ('outpost-defense', 45),
    -- 誰でも知っている定番
    ('solitaire', 40),
    ('number-place', 30),
    ('reversi', 20),
    ('block-drop', 10)
) AS v(slug, priority)
JOIN contents c ON c.slug = v.slug;
