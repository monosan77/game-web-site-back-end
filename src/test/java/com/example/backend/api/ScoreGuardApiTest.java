package com.example.backend.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

// 不正なスコアへの対策（doc-repo/03-api/api-design.md「不正なスコアへの対策」）
class ScoreGuardApiTest extends ApiTestBase {

    // スネークの上限（R__contents.sql の max_score）
    private static final String GAME = "snake";
    private static final int SNAKE_MAX_SCORE = 13_000;

    @Test
    void 上限を超えるスコアは登録しない_ちょうど上限なら登録できる() throws Exception {
        LoginUser user = registerAndLogin("上限");

        submit(user, SNAKE_MAX_SCORE + 1)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_INPUT"));
        mockMvc.perform(get("/api/v1/contents/{slug}/ranking", GAME))
                .andExpect(jsonPath("$.rankings.length()").value(0));

        submit(user, SNAKE_MAX_SCORE).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/contents/{slug}/ranking", GAME))
                .andExpect(jsonPath("$.rankings[0].score").value(SNAKE_MAX_SCORE));
    }

    @Test
    void 同じユーザーのスコアの送信は1分に20回まで_ほかのユーザーには影響しない() throws Exception {
        LoginUser user = registerAndLogin("連続");
        LoginUser other = registerAndLogin("ほかの人");

        for (int i = 0; i < 20; i++) {
            submit(user, 100 + i).andExpect(status().isOk());
        }
        submit(user, 200)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.errorCode").value("TOO_MANY_REQUESTS"));

        submit(other, 100).andExpect(status().isOk());
    }

    @Test
    void すべてのゲームにスコアの上限が決まっていて_ツールには決まっていない() {
        // 新しいゲームを足すとき、R__contents.sql の max_score を入れ忘れないようにする
        List<String> gamesWithoutMax = jdbcTemplate.queryForList(
                "SELECT slug FROM contents WHERE type = 'GAME' AND (max_score IS NULL OR max_score <= 0)", String.class);
        assertThat(gamesWithoutMax).as("max_score が決まっていないゲーム").isEmpty();

        List<String> toolsWithMax = jdbcTemplate.queryForList(
                "SELECT slug FROM contents WHERE type = 'TOOL' AND max_score IS NOT NULL", String.class);
        assertThat(toolsWithMax).as("max_score が入っているツール").isEmpty();
    }

    private ResultActions submit(LoginUser user, int score) throws Exception {
        return mockMvc.perform(user.auth(post("/api/v1/contents/{slug}/scores", GAME))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("score", score))));
    }
}
