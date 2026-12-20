package com.example.backend.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.backend.service.AbyssGraveService;
import com.example.backend.service.AbyssWeek;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** 深淵の墓標のみんなの墓標と進み具合（doc-repo/03-api/api-design.md「Abyss API」） */
class AbyssApiTest extends ApiTestBase {

    private static final String PLAYER = "X-Abyss-Player";

    @Autowired
    private AbyssGraveService graveService;

    @Test
    void 名前を決めると_そのあとに建てた墓標にその名前が出る() throws Exception {
        UUID alice = UUID.randomUUID();
        createGrave(alice, 3, Map.of("gold", 10, "weapons", List.of())).andExpect(status().isCreated());
        setName(alice, "  アリス  ").andExpect(status().isOk()).andExpect(jsonPath("$.name").value("アリス"));
        createGrave(alice, 3, Map.of("gold", 10, "weapons", List.of())).andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/abyss/graves").param("week", week()).param("floor", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.graves.length()").value(2))
                .andExpect(jsonPath("$.graves[0].name").value("アリス"))
                // 名前を決める前に建てた墓標は「名もなき冒険者」のまま
                .andExpect(jsonPath("$.graves[1].name").value("名もなき冒険者"))
                // 冒険者の ID と遺品の中身は出さない
                .andExpect(jsonPath("$.graves[0].playerId").doesNotExist())
                .andExpect(jsonPath("$.graves[0].loot").doesNotExist());
    }

    @Test
    void 名前は前後の空白を除いて1から12文字で_使えない言葉は弾く() throws Exception {
        setName(UUID.randomUUID(), "あ".repeat(13)).andExpect(status().isBadRequest());
        setName(UUID.randomUUID(), "   ").andExpect(status().isBadRequest());
        setName(UUID.randomUUID(), "ﾊﾞｰｶ").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_INPUT"));
        setName(UUID.randomUUID(), "あ".repeat(12)).andExpect(status().isOk());
    }

    @Test
    void 階の墓標は9個までで_自分の墓標_遺品が残っているもの_新しいものの順() throws Exception {
        UUID me = UUID.randomUUID();
        createGrave(me, 5, Map.of("gold", 0, "weapons", List.of())).andExpect(status().isCreated());
        for (int i = 0; i < 10; i++) {
            createGrave(UUID.randomUUID(), 5, Map.of("gold", 0, "weapons", List.of())).andExpect(status().isCreated());
        }
        UUID withLoot = UUID.randomUUID();
        createGrave(withLoot, 5, Map.of("gold", 50, "weapons", List.of())).andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/abyss/graves").param("week", week()).param("floor", "5").header(PLAYER, me))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.graves.length()").value(9))
                .andExpect(jsonPath("$.graves[0].own").value(true))
                .andExpect(jsonPath("$.graves[1].own").value(false))
                .andExpect(jsonPath("$.graves[1].hasLoot").value(true))
                .andExpect(jsonPath("$.graves[2].hasLoot").value(false))
                .andExpect(jsonPath("$.stones").value(3));

        // ほかの階・ほかの週の墓標は出ない。今週と先週より前の週は 400
        mockMvc.perform(get("/api/v1/abyss/graves").param("week", week()).param("floor", "6"))
                .andExpect(jsonPath("$.graves.length()").value(0));
        mockMvc.perform(get("/api/v1/abyss/graves")
                        .param("week", String.valueOf(AbyssWeek.current() - 2)).param("floor", "5"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 遺品は早い者勝ちで_遅れた人には先に拾った人の名前を伝える() throws Exception {
        UUID owner = UUID.randomUUID();
        UUID bob = UUID.randomUUID();
        UUID carol = UUID.randomUUID();
        setName(bob, "ボブ").andExpect(status().isOk());
        String id = graveId(createGrave(owner, 7, Map.of("gold", 120, "weapons", List.of(sword()))));

        take(id, bob).andExpect(status().isOk())
                .andExpect(jsonPath("$.gold").value(120))
                .andExpect(jsonPath("$.weapons[0].name").value("鋼の剣"))
                .andExpect(jsonPath("$.weapons[0].aff[0].k").value("atkP"))
                .andExpect(jsonPath("$.own").value(false));
        take(id, carol).andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("GRAVE_TAKEN"))
                .andExpect(jsonPath("$.message").value("ひと足遅かった。ボブ さんが先に拾っていった"));
        // 本人も、拾われたあとは取り戻せない
        take(id, owner).andExpect(status().isConflict());

        mockMvc.perform(get("/api/v1/abyss/graves").param("week", week()).param("floor", "7"))
                .andExpect(jsonPath("$.graves[0].hasLoot").value(false))
                .andExpect(jsonPath("$.graves[0].takenBy").value("ボブ"));
        mockMvc.perform(get("/api/v1/abyss/my-graves").header(PLAYER, owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.graves[0].floor").value(7))
                .andExpect(jsonPath("$.graves[0].takenBy").value("ボブ"))
                .andExpect(jsonPath("$.graves[0].takenByOwner").value(false));
        mockMvc.perform(get("/api/v1/abyss/my-graves")).andExpect(status().isBadRequest());
    }

    @Test
    void 自分の墓標は古い週でも取り戻せるが_ほかの人の古い墓標は拾えない() throws Exception {
        UUID owner = UUID.randomUUID();
        String id = graveId(createGrave(owner, 2, Map.of("gold", 30, "weapons", List.of())));
        jdbcTemplate.update("UPDATE abyss_graves SET week = week - 3 WHERE id = ?::uuid", id);

        take(id, UUID.randomUUID()).andExpect(status().isNotFound());
        take(id, owner).andExpect(status().isOk()).andExpect(jsonPath("$.own").value(true))
                .andExpect(jsonPath("$.gold").value(30));
        mockMvc.perform(get("/api/v1/abyss/my-graves").header(PLAYER, owner))
                .andExpect(jsonPath("$.graves[0].takenByOwner").value(true));
    }

    @Test
    void ありえない遺品は外して墓標だけ建てる() throws Exception {
        UUID owner = UUID.randomUUID();
        Map<String, Object> strong = new HashMap<>(sword());
        strong.put("atk", 9999);
        createGrave(owner, 4, Map.of("gold", 10, "weapons", List.of(strong)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lootAccepted").value(false));
        createGrave(owner, 4, Map.of("gold", 99_999_999, "weapons", List.of()))
                .andExpect(jsonPath("$.lootAccepted").value(false));

        mockMvc.perform(get("/api/v1/abyss/graves").param("week", week()).param("floor", "4"))
                .andExpect(jsonPath("$.graves.length()").value(2))
                .andExpect(jsonPath("$.graves[0].hasLoot").value(false))
                .andExpect(jsonPath("$.graves[1].hasLoot").value(false));
    }

    @Test
    void 使えない言葉の一言は点々にし_知らない形は石の墓標にする() throws Exception {
        UUID owner = UUID.randomUUID();
        Map<String, Object> body = graveBody(owner, 1, Map.of("gold", 0, "weapons", List.of()));
        body.put("message", "ここ　自由な文字　逃げろ");
        body.put("style", "gold");
        postGrave(body).andExpect(status().isCreated());
        body.put("message", "この先　骸骨　逃げろ");
        body.put("style", "crystal");
        postGrave(body).andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/abyss/graves").param("week", week()).param("floor", "1"))
                .andExpect(jsonPath("$.graves[0].message").value("この先　骸骨　逃げろ"))
                .andExpect(jsonPath("$.graves[0].style").value("crystal"))
                .andExpect(jsonPath("$.graves[1].message").value("……"))
                .andExpect(jsonPath("$.graves[1].style").value("stone"));
    }

    @Test
    void 古い墓標は後片付けで消える() throws Exception {
        String old = graveId(createGrave(UUID.randomUUID(), 1, Map.of("gold", 0, "weapons", List.of())));
        createGrave(UUID.randomUUID(), 1, Map.of("gold", 0, "weapons", List.of())).andExpect(status().isCreated());
        jdbcTemplate.update("UPDATE abyss_graves SET week = week - 9 WHERE id = ?::uuid", old);

        assertThat(graveService.deleteOld()).isEqualTo(1);
        Integer left = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM abyss_graves", Integer.class);
        assertThat(left).isEqualTo(1);
    }

    @Test
    void 進み具合は_ログインした人だけが版を確かめて保存できる() throws Exception {
        mockMvc.perform(get("/api/v1/abyss/save")).andExpect(status().isUnauthorized());
        LoginUser user = registerAndLogin("アリス");
        mockMvc.perform(get("/api/v1/abyss/save").cookie(user.cookies())).andExpect(status().isNotFound());

        putSave(user, Map.of("bank", 100), null).andExpect(status().isOk()).andExpect(jsonPath("$.revision").value(1));
        putSave(user, Map.of("bank", 200), 1).andExpect(status().isOk()).andExpect(jsonPath("$.revision").value(2));
        // ほかの PC が古い版をもとに保存しようとすると 409
        putSave(user, Map.of("bank", 999), 1).andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("SAVE_CONFLICT"));
        putSave(user, Map.of("bank", 999), null).andExpect(status().isConflict());

        mockMvc.perform(get("/api/v1/abyss/save").cookie(user.cookies()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bank").value(200))
                .andExpect(jsonPath("$.revision").value(2));

        // 大きすぎる進み具合は保存しない
        putSave(user, Map.of("big", "あ".repeat(100_000)), 2).andExpect(status().isBadRequest());

        // 退会すると消える
        mockMvc.perform(user.auth(delete("/api/v1/me"))).andExpect(status().isNoContent());
        Integer saves = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM abyss_saves", Integer.class);
        assertThat(saves).isZero();
    }

    private static String week() {
        return String.valueOf(AbyssWeek.current());
    }

    /** 拾ったときのままの良品の剣（front-end の makeWeapon で出るもの） */
    private static Map<String, Object> sword() {
        Map<String, Object> w = new HashMap<>();
        w.put("id", "m4x1k2a93812");
        w.put("type", "sword");
        w.put("rar", 1);
        w.put("atk", 9);
        w.put("aff", List.of(Map.of("k", "atkP", "v", 14)));
        w.put("skill", null);
        w.put("name", "鋼の剣");
        w.put("value", 32);
        return w;
    }

    private Map<String, Object> graveBody(UUID playerId, int floor, Map<String, Object> loot) {
        Map<String, Object> body = new HashMap<>();
        body.put("playerId", playerId);
        body.put("week", AbyssWeek.current());
        body.put("floor", floor);
        body.put("x", 100);
        body.put("y", 200);
        body.put("message", "この先　骸骨　逃げろ");
        body.put("style", "stone");
        body.put("loot", loot);
        return body;
    }

    private ResultActions createGrave(UUID playerId, int floor, Map<String, Object> loot) throws Exception {
        return postGrave(graveBody(playerId, floor, loot));
    }

    private ResultActions postGrave(Map<String, Object> body) throws Exception {
        return mockMvc.perform(post("/api/v1/abyss/graves").with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json(body)));
    }

    private String graveId(ResultActions result) throws Exception {
        String body = result.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return jsonMapper.readTree(body).get("id").asString();
    }

    private ResultActions take(String graveId, UUID playerId) throws Exception {
        return mockMvc.perform(post("/api/v1/abyss/graves/{id}/take", graveId).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("playerId", playerId))));
    }

    private ResultActions setName(UUID playerId, String name) throws Exception {
        return mockMvc.perform(put("/api/v1/abyss/players/{id}", playerId).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("name", name))));
    }

    private ResultActions putSave(LoginUser user, Map<String, Object> data, Integer revision) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("data", data);
        body.put("revision", revision);
        return mockMvc.perform(user.auth(put("/api/v1/abyss/save"))
                .contentType(MediaType.APPLICATION_JSON).content(json(body)));
    }
}
