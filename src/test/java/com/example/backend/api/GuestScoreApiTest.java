package com.example.backend.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.backend.security.ClientIp;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** ログインせずに名前を入れてランキングに登録する（doc-repo/03-api/api-design.md「ゲストのスコア登録」） */
class GuestScoreApiTest extends ApiTestBase {

    @Test
    void ゲストのスコアは_ログインしたユーザーと同じランキングに並ぶ() throws Exception {
        LoginUser alice = registerAndLogin("アリス");
        UUID guest = UUID.randomUUID();

        submitAsUser(alice, 200);
        submitGuest(guest, "ゲストのボブ", 100).andExpect(status().isOk()).andExpect(jsonPath("$.rank").value(2));
        submitGuest(guest, "ゲストのボブ", 300).andExpect(status().isOk()).andExpect(jsonPath("$.rank").value(1));
        // 自己ベストより低いスコアを出しても、順位は自己ベストで決まる
        submitGuest(guest, "ボブ", 50).andExpect(status().isOk()).andExpect(jsonPath("$.rank").value(1));

        // 同じゲストは1行（自己ベスト）で、名前は最後に送ったもの。guestId は出さない
        mockMvc.perform(get("/api/v1/contents/{slug}/ranking", GAME_SLUG))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rankings.length()").value(2))
                .andExpect(jsonPath("$.rankings[0].nickname").value("ボブ"))
                .andExpect(jsonPath("$.rankings[0].score").value(300))
                .andExpect(jsonPath("$.rankings[0].isGuest").value(true))
                .andExpect(jsonPath("$.rankings[0].iconUrl").doesNotExist())
                .andExpect(jsonPath("$.rankings[0].guestId").doesNotExist())
                .andExpect(jsonPath("$.rankings[1].nickname").value("アリス"))
                .andExpect(jsonPath("$.rankings[1].isGuest").value(false))
                .andExpect(jsonPath("$.pagination.totalCount").value(2));

        // ログインしたユーザーの順位にもゲストを数える
        mockMvc.perform(get("/api/v1/contents/{slug}", GAME_SLUG).cookie(alice.cookies()))
                .andExpect(jsonPath("$.myBestScore").value(200))
                .andExpect(jsonPath("$.myRank").value(2));

        // プレイ履歴には記録しない
        Integer histories = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM play_histories", Integer.class);
        assertThat(histories).isEqualTo(1);
    }

    @Test
    void ゲストが違えば別の人として並ぶ() throws Exception {
        submitGuest(UUID.randomUUID(), "ひとり目", 100).andExpect(status().isOk());
        submitGuest(UUID.randomUUID(), "ふたり目", 100).andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/contents/{slug}/ranking", GAME_SLUG))
                .andExpect(jsonPath("$.rankings.length()").value(2))
                .andExpect(jsonPath("$.pagination.totalCount").value(2));
    }

    @Test
    void 名前は前後の空白を除いて1から20文字() throws Exception {
        submitGuest(UUID.randomUUID(), "   ", 100).andExpect(status().isBadRequest());
        submitGuest(UUID.randomUUID(), "あ".repeat(21), 100).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_INPUT"));
        submitGuest(UUID.randomUUID(), "改行\nあり", 100).andExpect(status().isBadRequest());

        UUID guest = UUID.randomUUID();
        submitGuest(guest, "  " + "あ".repeat(20) + "  ", 100).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/contents/{slug}/ranking", GAME_SLUG))
                .andExpect(jsonPath("$.rankings[0].nickname").value("あ".repeat(20)));
    }

    @Test
    void 不適切な名前や0点は登録できない() throws Exception {
        submitGuest(UUID.randomUUID(), "ﾊﾞｰｶ", 100).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.message").value("この名前は使えません。別の名前にしてください"));
        submitGuest(UUID.randomUUID(), "ピコプラ運営", 100).andExpect(status().isBadRequest());
        submitGuest(UUID.randomUUID(), "ふつうの名前", 0).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("0点はランキングに登録できません"));

        mockMvc.perform(get("/api/v1/contents/{slug}/ranking", GAME_SLUG))
                .andExpect(jsonPath("$.rankings.length()").value(0));
    }

    @Test
    void ゲストIDがないと登録できない() throws Exception {
        mockMvc.perform(post("/api/v1/contents/{slug}/guest-scores", GAME_SLUG)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("score", 100, "nickname", "名無し"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ツールや上限を超えるスコアは登録できない() throws Exception {
        mockMvc.perform(post("/api/v1/contents/{slug}/guest-scores", TOOL_SLUG)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("score", 100, "guestId", UUID.randomUUID().toString(), "nickname", "ツール"))))
                .andExpect(status().isBadRequest());

        Integer max = jdbcTemplate.queryForObject(
                "SELECT max_score FROM contents WHERE slug = ?", Integer.class, GAME_SLUG);
        submitGuest(UUID.randomUUID(), "ずる", max + 1).andExpect(status().isBadRequest());
    }

    @Test
    void 同じゲストの送信は1分間に20回まで() throws Exception {
        UUID guest = UUID.randomUUID();
        for (int i = 1; i <= 20; i++) {
            submitGuest(guest, "連打", i).andExpect(status().isOk());
        }
        submitGuest(guest, "連打", 21).andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.errorCode").value("TOO_MANY_REQUESTS"));
    }

    @Test
    void 同じIPアドレスからのゲストの送信は1分間に60回まで() throws Exception {
        // ゲストの ID を作り直しても、同じ IP アドレスなら数える
        for (int i = 0; i < 60; i++) {
            submitGuestFromIp(UUID.randomUUID(), "203.0.113.5", 10).andExpect(status().isOk());
        }
        submitGuestFromIp(UUID.randomUUID(), "203.0.113.5", 10).andExpect(status().isTooManyRequests());
        // 別の IP アドレスは数えない
        submitGuestFromIp(UUID.randomUUID(), "203.0.113.6", 10).andExpect(status().isOk());
    }

    private ResultActions submitGuest(UUID guestId, String nickname, int score) throws Exception {
        return mockMvc.perform(post("/api/v1/contents/{slug}/guest-scores", GAME_SLUG)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("score", score, "guestId", guestId.toString(), "nickname", nickname))));
    }

    private ResultActions submitGuestFromIp(UUID guestId, String ip, int score) throws Exception {
        return mockMvc.perform(post("/api/v1/contents/{slug}/guest-scores", GAME_SLUG)
                .with(csrf())
                .header(ClientIp.HEADER, ip)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("score", score, "guestId", guestId.toString(), "nickname", "回線"))));
    }

    private void submitAsUser(LoginUser user, int score) throws Exception {
        mockMvc.perform(user.auth(post("/api/v1/contents/{slug}/scores", GAME_SLUG))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("score", score))))
                .andExpect(status().isOk());
    }
}
