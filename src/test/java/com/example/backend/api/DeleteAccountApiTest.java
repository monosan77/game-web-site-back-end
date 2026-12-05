package com.example.backend.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.backend.security.AuthCookies;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;

// 退会（doc-repo/03-api/api-design.md「退会（アカウントの削除）」）
class DeleteAccountApiTest extends ApiTestBase {

    private static final String GAME = "snake";
    private static final String FAVORITE = "2048";

    @Test
    void 退会すると_アカウントとデータがすべて消え_ログインもできなくなる() throws Exception {
        LoginUser user = registerAndLogin("退会する人");
        useService(user, 500);

        MockHttpServletResponse response = mockMvc.perform(user.auth(delete("/api/v1/me")))
                .andExpect(status().isNoContent())
                .andReturn()
                .getResponse();

        // ログインの Cookie が消える
        assertThat(response.getCookie(AuthCookies.ACCESS_TOKEN).getMaxAge()).isZero();
        assertThat(response.getCookie(AuthCookies.REFRESH_TOKEN).getMaxAge()).isZero();

        // 古い Cookie では使えない・ログインもできない
        mockMvc.perform(get("/api/v1/me").cookie(user.cookies())).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/auth/refresh").cookie(user.refreshToken()).with(csrf()))
                .andExpect(status().isUnauthorized());
        assertThat(login(user.email(), PASSWORD).getStatus()).isEqualTo(401);

        // データが残っていない
        for (String table : new String[] {"users", "scores", "favorites", "play_histories", "refresh_tokens"}) {
            assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Long.class)).as(table).isZero();
        }
        mockMvc.perform(get("/api/v1/contents/{slug}/ranking", GAME)).andExpect(jsonPath("$.rankings.length()").value(0));
        mockMvc.perform(get("/api/v1/contents/{slug}", FAVORITE)).andExpect(jsonPath("$.favoriteCount").value(0));
    }

    @Test
    void ほかの人のデータは消えない() throws Exception {
        LoginUser leaving = registerAndLogin("退会する人");
        LoginUser staying = registerAndLogin("残る人");
        useService(leaving, 500);
        useService(staying, 300);

        mockMvc.perform(leaving.auth(delete("/api/v1/me"))).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/me").cookie(staying.cookies()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("残る人"));
        mockMvc.perform(get("/api/v1/contents/{slug}/ranking", GAME))
                .andExpect(jsonPath("$.rankings.length()").value(1))
                .andExpect(jsonPath("$.rankings[0].nickname").value("残る人"));
        // お気に入り数は、残る人の分だけになる
        mockMvc.perform(get("/api/v1/contents/{slug}", FAVORITE)).andExpect(jsonPath("$.favoriteCount").value(1));
    }

    @Test
    void 退会したあと_同じメールアドレスで登録し直せる() throws Exception {
        LoginUser user = registerAndLogin("登録し直す人");
        mockMvc.perform(user.auth(delete("/api/v1/me"))).andExpect(status().isNoContent());

        register(user.email(), PASSWORD, "登録し直した人");
        assertThat(login(user.email(), PASSWORD).getStatus()).isEqualTo(200);
    }

    @Test
    void ログインしていないと退会できない() throws Exception {
        mockMvc.perform(delete("/api/v1/me").with(csrf())).andExpect(status().isUnauthorized());
    }

    @Test
    void CSRFトークンがないと退会できない() throws Exception {
        LoginUser user = registerAndLogin("CSRF");

        mockMvc.perform(delete("/api/v1/me").cookie(user.cookies())).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/me").cookie(user.cookies())).andExpect(status().isOk());
    }

    // スコア（とプレイ履歴）とお気に入りを作る
    private void useService(LoginUser user, int score) throws Exception {
        mockMvc.perform(user.auth(post("/api/v1/contents/{slug}/scores", GAME))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("score", score))))
                .andExpect(status().isOk());
        String contentId = jsonMapper.readTree(mockMvc.perform(get("/api/v1/contents/{slug}", FAVORITE))
                        .andReturn().getResponse().getContentAsString())
                .get("id").asString();
        mockMvc.perform(user.auth(post("/api/v1/favorites"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("contentId", contentId))))
                .andExpect(status().isCreated());
    }
}
