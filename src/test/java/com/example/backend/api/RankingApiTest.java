package com.example.backend.api;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class RankingApiTest extends ApiTestBase {

    @Test
    void スコアを登録すると_ランキングと詳細に反映される() throws Exception {
        LoginUser alice = registerAndLogin("アリス");
        LoginUser bob = registerAndLogin("ボブ");

        submitScore(alice, 100).andExpect(jsonPath("$.rank").value(1));
        submitScore(bob, 300).andExpect(jsonPath("$.rank").value(1));
        // 自己ベストより低いスコアを出しても、順位は自己ベストで決まる
        submitScore(alice, 50).andExpect(jsonPath("$.rank").value(2));

        // ランキングは1人1行（自己ベスト）で、高い順に並ぶ
        mockMvc.perform(get("/api/v1/contents/{slug}/ranking", GAME_SLUG))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rankings.length()").value(2))
                .andExpect(jsonPath("$.rankings[0].nickname").value("ボブ"))
                .andExpect(jsonPath("$.rankings[0].score").value(300))
                .andExpect(jsonPath("$.rankings[0].rank").value(1))
                .andExpect(jsonPath("$.rankings[1].nickname").value("アリス"))
                .andExpect(jsonPath("$.rankings[1].score").value(100))
                .andExpect(jsonPath("$.rankings[1].rank").value(2))
                .andExpect(jsonPath("$.pagination.totalCount").value(2));

        mockMvc.perform(get("/api/v1/contents/{slug}", GAME_SLUG).cookie(alice.cookies()))
                .andExpect(jsonPath("$.myBestScore").value(100))
                .andExpect(jsonPath("$.myRank").value(2));
    }

    @Test
    void れい点はランキングに載せず_遊んだ記録だけ残す() throws Exception {
        LoginUser user = registerAndLogin("れいてん");

        mockMvc.perform(user.auth(post("/api/v1/contents/{slug}/scores", GAME_SLUG))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("score", 0))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rank").doesNotExist());

        mockMvc.perform(get("/api/v1/contents/{slug}/ranking", GAME_SLUG))
                .andExpect(jsonPath("$.rankings.length()").value(0))
                .andExpect(jsonPath("$.pagination.totalCount").value(0));
        Integer histories = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM play_histories", Integer.class);
        org.assertj.core.api.Assertions.assertThat(histories).isEqualTo(1);

        // 前に点数を出していれば、0点のときもその順位を返す
        submitScore(user, 50).andExpect(jsonPath("$.rank").value(1));
        mockMvc.perform(user.auth(post("/api/v1/contents/{slug}/scores", GAME_SLUG))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("score", 0))))
                .andExpect(jsonPath("$.rank").value(1));
    }

    @Test
    void ログインしていないとスコアを登録できない() throws Exception {
        mockMvc.perform(post("/api/v1/contents/{slug}/scores", GAME_SLUG)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("score", 100))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ツールにはスコアを登録できない() throws Exception {
        LoginUser user = registerAndLogin("ツール");

        mockMvc.perform(user.auth(post("/api/v1/contents/{slug}/scores", TOOL_SLUG))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("score", 100))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_INPUT"));
    }

    @Test
    void マイナスのスコアは登録できない() throws Exception {
        LoginUser user = registerAndLogin("マイナス");

        mockMvc.perform(user.auth(post("/api/v1/contents/{slug}/scores", GAME_SLUG))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("score", -1))))
                .andExpect(status().isBadRequest());
    }

    private ResultActions submitScore(LoginUser user, int score) throws Exception {
        return mockMvc.perform(user.auth(post("/api/v1/contents/{slug}/scores", GAME_SLUG))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("score", score))))
                .andExpect(status().isOk());
    }
}
