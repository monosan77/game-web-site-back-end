package com.example.backend.api;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.backend.TestcontainersConfiguration;
import com.example.backend.security.AuthCookies;
import com.example.backend.service.AbyssGuard;
import com.example.backend.service.LoginRateLimiter;
import com.example.backend.service.ScoreGuard;
import jakarta.servlet.http.Cookie;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

/**
 * API テストの共通部分。
 * Spring Boot を丸ごと起動し、Testcontainers の Postgres（本番と同じマイグレーション済み）に対して HTTP リクエストを送る。
 * ゲーム・ツール（contents）はマイグレーション（R__contents.sql）で入るものをそのまま使う。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
abstract class ApiTestBase {

    /** スコアを登録できるゲーム */
    protected static final String GAME_SLUG = "2048";
    /** スコアを登録できないツール */
    protected static final String TOOL_SLUG = "roulette";
    protected static final String PASSWORD = "password123";

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JsonMapper jsonMapper;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @Autowired
    private LoginRateLimiter loginRateLimiter;

    @Autowired
    private ScoreGuard scoreGuard;

    @Autowired
    private AbyssGuard abyssGuard;

    /** テストごとに、ユーザーが操作した結果（ユーザー・スコア・お気に入りなど）を消して空の状態から始める */
    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute("TRUNCATE users, refresh_tokens, favorites, scores, guests, play_histories, "
                + "abyss_saves, abyss_graves, abyss_players CASCADE");
        jdbcTemplate.update("UPDATE contents SET play_count = 0, favorite_count = 0");
        // ログイン・登録の試行回数も数え直す
        loginRateLimiter.clear();
        scoreGuard.clear();
        abyssGuard.clear();
    }

    /** ログイン済みユーザー。リクエストに Cookie を付けて使う */
    protected record LoginUser(String email, String nickname, Cookie accessToken, Cookie refreshToken) {

        Cookie[] cookies() {
            return new Cookie[] {accessToken, refreshToken};
        }

        /** 認証付き・CSRF トークン付きのリクエストにする */
        MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request) {
            return request.cookie(cookies()).with(csrf());
        }
    }

    protected void register(String email, String password, String nickname) throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", password, "nickname", nickname))))
                .andExpect(status().isCreated());
    }

    protected MockHttpServletResponse login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", password))))
                .andReturn()
                .getResponse();
    }

    /** ユーザーを新規登録してログインする */
    protected LoginUser registerAndLogin(String nickname) throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        register(email, PASSWORD, nickname);
        MockHttpServletResponse response = login(email, PASSWORD);
        return new LoginUser(email, nickname,
                response.getCookie(AuthCookies.ACCESS_TOKEN), response.getCookie(AuthCookies.REFRESH_TOKEN));
    }

    protected String json(Object body) throws Exception {
        return jsonMapper.writeValueAsString(body);
    }
}
