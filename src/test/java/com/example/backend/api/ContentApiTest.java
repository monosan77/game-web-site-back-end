package com.example.backend.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

class ContentApiTest extends ApiTestBase {

    @Test
    void ログインしなくても一覧を取得できる() throws Exception {
        mockMvc.perform(get("/api/v1/contents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contents.length()", greaterThan(0)))
                .andExpect(jsonPath("$.pagination.page").value(1));
    }

    @Test
    void 種類で絞り込める() throws Exception {
        mockMvc.perform(get("/api/v1/contents").param("type", "TOOL").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contents[*].type", everyItem(is("TOOL"))))
                .andExpect(jsonPath("$.contents[*].slug", hasItem(TOOL_SLUG)));
    }

    @Test
    void キーワードで検索できる() throws Exception {
        mockMvc.perform(get("/api/v1/contents").param("keyword", "2048"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contents[*].slug", hasItem(GAME_SLUG)));
    }

    @Test
    void ログインしなくても詳細を取得できる() throws Exception {
        mockMvc.perform(get("/api/v1/contents/{slug}", GAME_SLUG))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value(GAME_SLUG))
                .andExpect(jsonPath("$.type").value("GAME"))
                .andExpect(jsonPath("$.howToPlay").isNotEmpty())
                // 未ログインのときは isFavorite が false、自分のスコア・順位は null
                .andExpect(jsonPath("$.isFavorite").value(false))
                .andExpect(jsonPath("$.myBestScore").value(nullValue()))
                .andExpect(jsonPath("$.myRank").value(nullValue()));
    }

    @Test
    void ツールの詳細によくある質問と更新日時が入り_ないものは空配列() throws Exception {
        mockMvc.perform(get("/api/v1/contents/{slug}", TOOL_SLUG))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.faq.length()", greaterThan(0)))
                .andExpect(jsonPath("$.faq[0].question").isNotEmpty())
                .andExpect(jsonPath("$.faq[0].answer").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());

        // よくある質問は少しずつ足していくため、slug を決めずに、まだないものを探す
        String slugWithoutFaq = jdbcTemplate.queryForObject(
                "SELECT slug FROM contents WHERE faq IS NULL AND published_at IS NOT NULL ORDER BY slug LIMIT 1",
                String.class);
        mockMvc.perform(get("/api/v1/contents/{slug}", slugWithoutFaq))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.faq.length()").value(0));
    }

    @Test
    void 一覧に更新日時が入り_遊ばれても変わらない() throws Exception {
        String before = jdbcTemplate.queryForObject(
                "SELECT updated_at::text FROM contents WHERE slug = ?", String.class, GAME_SLUG);

        mockMvc.perform(post("/api/v1/contents/{slug}/plays", GAME_SLUG).with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/contents").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contents[0].updatedAt").isNotEmpty());
        String after = jdbcTemplate.queryForObject(
                "SELECT updated_at::text FROM contents WHERE slug = ?", String.class, GAME_SLUG);
        org.assertj.core.api.Assertions.assertThat(after).isEqualTo(before);
    }

    @Test
    void 存在しないslugは404() throws Exception {
        mockMvc.perform(get("/api/v1/contents/{slug}", "no-such-game"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("NOT_FOUND"));
    }

    @Test
    void プレイ画面を開くとログインしていなくてもプレイ回数が増える() throws Exception {
        mockMvc.perform(post("/api/v1/contents/{slug}/plays", GAME_SLUG).with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/contents/{slug}", GAME_SLUG))
                .andExpect(jsonPath("$.playCount").value(1));
    }

    @Test
    void おすすめは優先度の高い順に並び_期間の終わったものは出ない() throws Exception {
        jdbcTemplate.execute("DELETE FROM recommended_contents");
        recommend("snake", 10, "now() - interval '1 day'", null);
        recommend("2048", 30, "now() - interval '1 day'", null);
        recommend("breakout", 20, "now() - interval '1 day'", null);
        // 優先度は一番高いが、期間が終わっている
        recommend("minesweeper", 100, "now() - interval '2 day'", "now() - interval '1 day'");

        mockMvc.perform(get("/api/v1/contents").param("type", "GAME").param("recommend", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contents[*].slug", contains("2048", "breakout", "snake")))
                .andExpect(jsonPath("$.contents[*].recommended", everyItem(is(true))))
                .andExpect(jsonPath("$.pagination.totalCount").value(3));

        // ページ送りでも優先度の順のまま
        mockMvc.perform(get("/api/v1/contents").param("recommend", "true").param("size", "2").param("page", "2"))
                .andExpect(jsonPath("$.contents[*].slug", contains("snake")))
                .andExpect(jsonPath("$.pagination.totalPages").value(2));

        // 並び順を指定したときは、その順（タイトル順: 2048・スネーク・ブロック崩し）
        mockMvc.perform(get("/api/v1/contents").param("recommend", "true").param("sort", "title"))
                .andExpect(jsonPath("$.contents[*].slug", contains("2048", "snake", "breakout")));
    }

    private void recommend(String slug, int priority, String startAt, String endAt) {
        jdbcTemplate.update("INSERT INTO recommended_contents (content_id, priority, start_at, end_at) "
                + "SELECT id, ?, " + startAt + ", " + (endAt == null ? "NULL" : endAt) + " FROM contents WHERE slug = ?",
                priority, slug);
    }

    @Test
    void カテゴリ一覧を取得できる() throws Exception {
        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk());
    }
}
