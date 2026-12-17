package com.example.backend.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.backend.security.AuthCookies;
import jakarta.servlet.http.Cookie;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;

class AuthApiTest extends ApiTestBase {

    @Test
    void 登録してログインすると_Cookieでログイン中のユーザーを取得できる() throws Exception {
        LoginUser user = registerAndLogin("たろう");

        assertThat(user.accessToken()).isNotNull();
        assertThat(user.accessToken().isHttpOnly()).isTrue();
        assertThat(user.refreshToken()).isNotNull();

        mockMvc.perform(get("/api/v1/me").cookie(user.cookies()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("たろう"))
                .andExpect(jsonPath("$.provider").value("EMAIL"));
    }

    @Test
    void 同じメールアドレスでは登録できない() throws Exception {
        register("dup@example.com", PASSWORD, "一人目");

        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "dup@example.com", "password", PASSWORD, "nickname", "二人目"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("EMAIL_ALREADY_EXISTS"));
    }

    @Test
    void 短すぎるパスワードでは登録できない() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "short@example.com", "password", "1234567", "nickname", "短い"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_INPUT"));
    }

    @Test
    void 使えないニックネームでは登録できない() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "ng@example.com", "password", PASSWORD, "nickname", "ピコプラ公式"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("この名前は使えません。別の名前にしてください"));
    }

    @Test
    void パスワードが違うとログインできない() throws Exception {
        register("wrong@example.com", PASSWORD, "まちがい");

        MockHttpServletResponse response = login("wrong@example.com", "wrong-password");

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getCookie(AuthCookies.ACCESS_TOKEN)).isNull();
    }

    @Test
    void ログインしていないと_me_は401() throws Exception {
        mockMvc.perform(get("/api/v1/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void CSRFトークンがないPOSTは拒否される() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "csrf@example.com", "password", PASSWORD, "nickname", "CSRF"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void リフレッシュすると新しいトークンが発行され_古いリフレッシュトークンは使えなくなる() throws Exception {
        LoginUser user = registerAndLogin("リフレッシュ");

        MockHttpServletResponse refreshed = mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(user.refreshToken())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessTokenExpiresAt").exists())
                .andReturn()
                .getResponse();

        Cookie newAccessToken = refreshed.getCookie(AuthCookies.ACCESS_TOKEN);
        assertThat(newAccessToken).isNotNull();
        mockMvc.perform(get("/api/v1/me").cookie(newAccessToken))
                .andExpect(status().isOk());

        // 使ったリフレッシュトークンは削除されている（ローテーション）
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(user.refreshToken())
                        .with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ログアウトするとCookieが消え_リフレッシュトークンも使えなくなる() throws Exception {
        LoginUser user = registerAndLogin("ログアウト");

        MockHttpServletResponse response = mockMvc.perform(user.auth(post("/api/v1/auth/logout")))
                .andExpect(status().isNoContent())
                .andReturn()
                .getResponse();

        assertThat(response.getCookie(AuthCookies.ACCESS_TOKEN).getMaxAge()).isZero();
        assertThat(response.getCookie(AuthCookies.REFRESH_TOKEN).getMaxAge()).isZero();

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(user.refreshToken())
                        .with(csrf()))
                .andExpect(status().isUnauthorized());
    }
}
