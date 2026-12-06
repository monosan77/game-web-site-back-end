package com.example.backend.api;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Timestamp;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

/**
 * 下書き（published_at が空）のゲーム・ツール（doc-repo/03-api/api-design.md「下書き（限定公開）」）。
 * 登録済みのゲームを1つ下書きに戻して確かめ、終わったら元に戻す。
 */
class DraftContentApiTest extends ApiTestBase {

    private static final String DRAFT_SLUG = "snake";

    private Timestamp originalPublishedAt;

    @BeforeEach
    void makeDraft() {
        originalPublishedAt = jdbcTemplate.queryForObject(
                "SELECT published_at FROM contents WHERE slug = ?", Timestamp.class, DRAFT_SLUG);
        jdbcTemplate.update("UPDATE contents SET published_at = NULL WHERE slug = ?", DRAFT_SLUG);
    }

    @AfterEach
    void restore() {
        jdbcTemplate.update("UPDATE contents SET published_at = ? WHERE slug = ?", originalPublishedAt, DRAFT_SLUG);
    }

    @Test
    void 下書きは一覧_検索_おすすめに出ない() throws Exception {
        jdbcTemplate.update("""
                INSERT INTO recommended_contents (content_id, priority, start_at)
                SELECT id, 1000, now() - interval '1 day' FROM contents WHERE slug = ?
                """, DRAFT_SLUG);
        try {
            mockMvc.perform(get("/api/v1/contents").param("size", "100"))
                    .andExpect(jsonPath("$.contents[*].slug", not(hasItem(DRAFT_SLUG))))
                    .andExpect(jsonPath("$.contents[*].slug", hasItem(GAME_SLUG)));
            mockMvc.perform(get("/api/v1/contents").param("category", "action").param("sort", "popular"))
                    .andExpect(jsonPath("$.contents[*].slug", not(hasItem(DRAFT_SLUG))));
            mockMvc.perform(get("/api/v1/contents").param("keyword", "スネーク"))
                    .andExpect(jsonPath("$.contents.length()").value(0))
                    .andExpect(jsonPath("$.pagination.totalCount").value(0));
            mockMvc.perform(get("/api/v1/contents").param("recommend", "true"))
                    .andExpect(jsonPath("$.contents[*].slug", not(hasItem(DRAFT_SLUG))));
        } finally {
            jdbcTemplate.update("DELETE FROM recommended_contents WHERE content_id = (SELECT id FROM contents WHERE slug = ?)",
                    DRAFT_SLUG);
        }
    }

    @Test
    void 下書きもURLを直接開けば詳細を取得でき_公開日時はnull() throws Exception {
        mockMvc.perform(get("/api/v1/contents/{slug}", DRAFT_SLUG))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value(DRAFT_SLUG))
                .andExpect(jsonPath("$.publishedAt").value(nullValue()));

        mockMvc.perform(get("/api/v1/contents/{slug}", GAME_SLUG))
                .andExpect(jsonPath("$.publishedAt").isNotEmpty());
    }

    @Test
    void 下書きでも遊んでスコアを登録し_ランキングを見られる() throws Exception {
        LoginUser user = registerAndLogin("ためし");

        mockMvc.perform(post("/api/v1/contents/{slug}/plays", DRAFT_SLUG).with(csrf()))
                .andExpect(status().isNoContent());
        mockMvc.perform(user.auth(post("/api/v1/contents/{slug}/scores", DRAFT_SLUG))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("score", 100))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/contents/{slug}/ranking", DRAFT_SLUG))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rankings[0].nickname").value("ためし"));
    }

    @Test
    void 下書きから公開に変えると_公開日時が入り_試しのスコアとプレイ回数が消える() throws Exception {
        LoginUser user = registerAndLogin("ためし");
        mockMvc.perform(post("/api/v1/contents/{slug}/plays", DRAFT_SLUG).with(csrf()));
        mockMvc.perform(user.auth(post("/api/v1/contents/{slug}/scores", DRAFT_SLUG))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("score", 100))))
                .andExpect(status().isOk());
        // 公開しているゲームのスコア・プレイ回数・公開日時は変わらないこと
        mockMvc.perform(post("/api/v1/contents/{slug}/plays", GAME_SLUG).with(csrf()));
        mockMvc.perform(user.auth(post("/api/v1/contents/{slug}/scores", GAME_SLUG))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("score", 200))))
                .andExpect(status().isOk());
        Timestamp gamePublishedAt = publishedAt(GAME_SLUG);

        // R__contents.sql では snake は公開（true）なので、流し直すと「下書き → 公開」になる
        runContentsMigration();

        assertThat(publishedAt(DRAFT_SLUG)).isNotNull();
        assertThat(publishedAt(GAME_SLUG)).isEqualTo(gamePublishedAt);
        assertThat(scoreCount(DRAFT_SLUG)).isZero();
        assertThat(scoreCount(GAME_SLUG)).isOne();
        mockMvc.perform(get("/api/v1/contents/{slug}", DRAFT_SLUG))
                .andExpect(jsonPath("$.playCount").value(0));
        mockMvc.perform(get("/api/v1/contents/{slug}", GAME_SLUG))
                .andExpect(jsonPath("$.playCount").value(1));

        // 公開したばかりなので、新着の先頭に出る
        mockMvc.perform(get("/api/v1/contents").param("sort", "latest"))
                .andExpect(jsonPath("$.contents[0].slug").value(DRAFT_SLUG));

        // もう一度流しても、公開日時は変わらない（公開のまま）
        Timestamp firstPublishedAt = publishedAt(DRAFT_SLUG);
        runContentsMigration();
        assertThat(publishedAt(DRAFT_SLUG)).isEqualTo(firstPublishedAt);
    }

    private void runContentsMigration() {
        new ResourceDatabasePopulator(new ClassPathResource("db/migration/R__contents.sql"))
                .execute(jdbcTemplate.getDataSource());
    }

    private Timestamp publishedAt(String slug) {
        return jdbcTemplate.queryForObject("SELECT published_at FROM contents WHERE slug = ?", Timestamp.class, slug);
    }

    private int scoreCount(String slug) {
        return jdbcTemplate.queryForObject(
                "SELECT count(*) FROM scores s JOIN contents c ON c.id = s.content_id WHERE c.slug = ?", Integer.class, slug);
    }
}
