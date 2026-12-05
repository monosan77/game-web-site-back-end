package com.example.backend.api;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.backend.security.ClientIp;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

// ログイン・新規登録の試行回数の制限（doc-repo/03-api/api-design.md「試行回数の制限」）。上限は application.yml の初期値
class RateLimitApiTest extends ApiTestBase {

    private static final String IP_A = "203.0.113.1";
    private static final String IP_B = "203.0.113.2";

    @Test
    void 同じIPからのログインは5分に10回まで_ほかのIPからはできる() throws Exception {
        register("ip@example.com", PASSWORD, "IP");

        for (int i = 0; i < 10; i++) {
            login("ip@example.com", PASSWORD, IP_A).andExpect(status().isOk());
        }
        login("ip@example.com", PASSWORD, IP_A)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.errorCode").value("TOO_MANY_REQUESTS"));

        login("ip@example.com", PASSWORD, IP_B).andExpect(status().isOk());
    }

    @Test
    void 同じメールアドレスで10回失敗すると_正しいパスワードでもログインできなくなる() throws Exception {
        register("victim@example.com", PASSWORD, "被害者");
        register("other@example.com", PASSWORD, "ほかの人");

        // IP を変えながら試しても（IP での制限にかからなくても）止まる
        for (int i = 0; i < 10; i++) {
            login("victim@example.com", "wrong-password", "198.51.100." + i).andExpect(status().isUnauthorized());
        }
        login("victim@example.com", PASSWORD, IP_A).andExpect(status().isTooManyRequests());
        // 大文字・小文字を変えても同じアドレスとして扱う
        login("Victim@Example.com", PASSWORD, IP_B).andExpect(status().isTooManyRequests());

        // ほかのメールアドレスには影響しない
        login("other@example.com", PASSWORD, IP_A).andExpect(status().isOk());
    }

    @Test
    void ログインに成功すると_失敗の回数は0に戻る() throws Exception {
        register("reset@example.com", PASSWORD, "数え直し");

        for (int round = 0; round < 2; round++) {
            for (int i = 0; i < 9; i++) {
                login("reset@example.com", "wrong-password", null).andExpect(status().isUnauthorized());
            }
            login("reset@example.com", PASSWORD, null).andExpect(status().isOk());
        }
    }

    @Test
    void 登録されていないメールアドレスでの失敗も数える() throws Exception {
        for (int i = 0; i < 10; i++) {
            login("nobody@example.com", "wrong-password", null).andExpect(status().isUnauthorized());
        }
        login("nobody@example.com", "wrong-password", null).andExpect(status().isTooManyRequests());
    }

    @Test
    void 同じIPからの新規登録は1時間に5回まで_ほかのIPからはできる() throws Exception {
        for (int i = 0; i < 5; i++) {
            registerFrom("user" + i + "@example.com", IP_A).andExpect(status().isCreated());
        }
        registerFrom("user5@example.com", IP_A)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.errorCode").value("TOO_MANY_REQUESTS"));

        registerFrom("user5@example.com", IP_B).andExpect(status().isCreated());
    }

    @Test
    void IPアドレスが分からないときは_IPでの制限をしない() throws Exception {
        register("noip@example.com", PASSWORD, "IPなし");

        // ヘッダーなし・形のおかしいヘッダーは「分からない」として扱い、全員を同じ送信元として数えない
        for (int i = 0; i < 11; i++) {
            login("noip@example.com", PASSWORD, null).andExpect(status().isOk());
            login("noip@example.com", PASSWORD, "not-an-ip").andExpect(status().isOk());
        }
    }

    private ResultActions login(String email, String password, String clientIp) throws Exception {
        var request = post("/api/v1/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("email", email, "password", password)));
        if (clientIp != null) {
            request.header(ClientIp.HEADER, clientIp);
        }
        return mockMvc.perform(request);
    }

    private ResultActions registerFrom(String email, String clientIp) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/register")
                .with(csrf())
                .header(ClientIp.HEADER, clientIp)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("email", email, "password", PASSWORD, "nickname", "登録"))));
    }
}
