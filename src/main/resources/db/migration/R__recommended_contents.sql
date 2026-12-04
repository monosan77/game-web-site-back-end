-- おすすめのゲーム・ツール（ホームの「おすすめゲーム」と、先頭のバナー）の「今の正しい内容」。
-- Flyway の繰り返し実行マイグレーション: このファイルの中身が変わると、次の起動で1回実行される（本番も同じ）。
-- R__contents.sql のあとに実行される（ファイル名の順）ため、ここに書く slug は contents に登録済みであること。
--
-- おすすめを変えるときは、このファイルの VALUES を書き換える（実行のたびに全件を入れ直す）。
-- ・ホームには、おすすめのうち新しく公開した順に4件が並び、いちばん新しいものがバナーに出る
--   （priority は今の API では並び順に使われていない。並び順を指定したくなったら API を変える）
-- ・start_at / end_at で期間を区切ることもできる（今は期限なし）

DELETE FROM recommended_contents;

INSERT INTO recommended_contents (content_id, priority, start_at)
SELECT c.id, v.priority, TIMESTAMPTZ '2026-12-01 00:00:00+09'
FROM (VALUES
    -- バナー向き（60秒で気軽に遊べ、サムネイルが華やか）
    ('jewel-match', 40),
    -- 定番で知っている人が多い
    ('2048', 30),
    -- 人気のジャンル（落ち物パズル）
    ('block-drop', 20),
    -- いちばん作り込まれたアクション
    ('star-shooter', 10)
) AS v(slug, priority)
JOIN contents c ON c.slug = v.slug;
