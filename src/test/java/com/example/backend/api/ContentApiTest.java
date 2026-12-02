package com.example.backend.api;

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
    void カテゴリ一覧を取得できる() throws Exception {
        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk());
    }
}
