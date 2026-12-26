package com.example.backend.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;

class FavoriteAndProfileApiTest extends ApiTestBase {

    @Test
    void お気に入りの登録と解除() throws Exception {
        LoginUser user = registerAndLogin("お気に入り");
        String contentId = contentId(GAME_SLUG);

        addFavorite(user, contentId).andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/favorites").cookie(user.cookies()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.favorites.length()").value(1))
                .andExpect(jsonPath("$.favorites[0].slug").value(GAME_SLUG));
        mockMvc.perform(get("/api/v1/contents/{slug}", GAME_SLUG).cookie(user.cookies()))
                .andExpect(jsonPath("$.isFavorite").value(true))
                .andExpect(jsonPath("$.favoriteCount").value(1));

        // 二重登録は 409
        addFavorite(user, contentId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ALREADY_EXISTS"));

        mockMvc.perform(user.auth(delete("/api/v1/favorites/{contentId}", contentId)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/favorites").cookie(user.cookies()))
                .andExpect(jsonPath("$.favorites.length()").value(0));
        mockMvc.perform(get("/api/v1/contents/{slug}", GAME_SLUG))
                .andExpect(jsonPath("$.favoriteCount").value(0));

        // 登録していないものの解除は 404
        mockMvc.perform(user.auth(delete("/api/v1/favorites/{contentId}", contentId)))
                .andExpect(status().isNotFound());
    }

    @Test
    void ログインしていないとお気に入りを使えない() throws Exception {
        mockMvc.perform(get("/api/v1/favorites"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void プロフィールに_お気に入り_最近遊んだゲーム_自分の順位が載る() throws Exception {
        LoginUser user = registerAndLogin("プロフィール");
        addFavorite(user, contentId(GAME_SLUG)).andExpect(status().isCreated());
        mockMvc.perform(user.auth(post("/api/v1/contents/{slug}/scores", GAME_SLUG))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("score", 1234))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/profile").cookie(user.cookies()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("プロフィール"))
                .andExpect(jsonPath("$.favoriteGames[0].slug").value(GAME_SLUG))
                .andExpect(jsonPath("$.recentlyPlayedGames[0].slug").value(GAME_SLUG))
                .andExpect(jsonPath("$.myRankings[0].content.slug").value(GAME_SLUG))
                .andExpect(jsonPath("$.myRankings[0].bestScore").value(1234))
                .andExpect(jsonPath("$.myRankings[0].rank").value(1));
    }

    @Test
    void プロフィールを編集できる_自己紹介を空にすると未設定になる() throws Exception {
        LoginUser user = registerAndLogin("変更前");

        updateProfile(user, "  変更後  ", "よろしく").andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/profile").cookie(user.cookies()))
                .andExpect(jsonPath("$.nickname").value("変更後"))
                .andExpect(jsonPath("$.bio").value("よろしく"));

        updateProfile(user, "変更後", "   ").andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/profile").cookie(user.cookies()))
                .andExpect(jsonPath("$.bio").doesNotExist());

        // 使えないニックネームには変えられない
        updateProfile(user, "fuck", "よろしく").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("この名前は使えません。別の名前にしてください"));
        mockMvc.perform(get("/api/v1/profile").cookie(user.cookies()))
                .andExpect(jsonPath("$.nickname").value("変更後"));
        updateProfile(user, "うんち", "よろしく").andExpect(status().isBadRequest());

        // 使えない言葉の入った自己紹介にも変えられない（名前もそのまま）
        updateProfile(user, "別の名前", "うんちが好き").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("自己紹介に使えない言葉が入っています。書き直してください"));
        mockMvc.perform(get("/api/v1/profile").cookie(user.cookies()))
                .andExpect(jsonPath("$.nickname").value("変更後"))
                .andExpect(jsonPath("$.bio").doesNotExist());
    }

    @Test
    void ニックネームを空にはできない() throws Exception {
        LoginUser user = registerAndLogin("空にしたい");

        updateProfile(user, "", null).andExpect(status().isBadRequest());
    }

    private String contentId(String slug) throws Exception {
        String body = mockMvc.perform(get("/api/v1/contents/{slug}", slug))
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode node = jsonMapper.readTree(body);
        return node.get("id").asString();
    }

    private ResultActions addFavorite(LoginUser user, String contentId)
            throws Exception {
        return mockMvc.perform(user.auth(post("/api/v1/favorites"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("contentId", contentId))));
    }

    private ResultActions updateProfile(LoginUser user, String nickname, String bio)
            throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("nickname", nickname);
        body.put("bio", bio);
        return mockMvc.perform(user.auth(put("/api/v1/profile"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(body)));
    }
}
