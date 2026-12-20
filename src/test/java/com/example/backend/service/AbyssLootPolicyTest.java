package com.example.backend.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.backend.dto.abyss.AbyssLoot;
import com.example.backend.dto.abyss.AbyssWeapon;
import com.example.backend.dto.abyss.AbyssWeapon.Affix;
import com.example.backend.dto.abyss.AbyssWeapon.Engraving;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 深淵の墓標の遺品の確かめ方（doc-repo/03-api/api-design.md「遺品の確かめ方」） */
class AbyssLootPolicyTest {

    private final AbyssLootPolicy policy = new AbyssLootPolicy();

    private static AbyssWeapon weapon(String type, int rar, int atk, List<Affix> aff, List<Engraving> en, Integer lv,
            String skill, String name, int value) {
        return new AbyssWeapon("abc123", type, rar, atk, aff, en, lv, lv == null ? null : 3, skill, name, value);
    }

    private boolean ok(AbyssWeapon w) {
        return policy.violation(new AbyssLoot(0, List.of(w)), 10).isEmpty();
    }

    @Test
    void 作り方どおりの武器は通る() {
        // はじめの錆びた剣
        assertThat(ok(new AbyssWeapon("start", "sword", 0, 2, List.of(), null, null, null, null, "錆びた剣", 5))).isTrue();
        // 伝説の弓（スキルは一筋）を +10 まで強化したもの
        assertThat(ok(weapon("bow", 4, 120, List.of(new Affix("crit", 18, null), new Affix("slay", 80, 4),
                        new Affix("hp", 2, null)), List.of(new Engraving("critD", 120), new Engraving("ward", 8)), 10,
                "pierce", "弓「一筋」", 900))).isTrue();
    }

    @Test
    void 作り方から外れた武器は弾く() {
        // 攻撃力が高すぎる
        assertThat(ok(weapon("sword", 0, 200, List.of(), null, null, null, "鋼の剣", 10))).isFalse();
        // ふつうの武器に付加効果がある
        assertThat(ok(weapon("sword", 0, 5, List.of(new Affix("atkP", 5, null)), null, null, null, "鋼の剣", 10)))
                .isFalse();
        // 付加効果の値が大きすぎる
        assertThat(ok(weapon("sword", 1, 5, List.of(new Affix("atkP", 50, null)), null, null, null, "鋼の剣", 10)))
                .isFalse();
        // 強化していないのに刻印がある
        assertThat(ok(weapon("sword", 1, 5, List.of(), List.of(new Engraving("crit", 3)), null, null, "鋼の剣", 10)))
                .isFalse();
        // 自由な名前
        assertThat(ok(weapon("sword", 1, 5, List.of(), null, null, null, "最強の剣", 10))).isFalse();
        // 伝説でないのにスキルがある・伝説のスキルが型に合わない
        assertThat(ok(weapon("sword", 2, 5, List.of(), null, null, "fire", "鋼の剣", 10))).isFalse();
        assertThat(ok(weapon("sword", 4, 5, List.of(), null, null, "pierce", "剣「一筋」", 10))).isFalse();
        // 売値が高すぎる（売って金にできるため）
        assertThat(ok(weapon("sword", 1, 5, List.of(), null, null, null, "鋼の剣", 100_000))).isFalse();
    }

    @Test
    void 金はその階で拾える多めの見積もりまで() {
        assertThat(policy.violation(new AbyssLoot((int) AbyssLootPolicy.maxGold(10), List.of()), 10)).isEmpty();
        assertThat(policy.violation(new AbyssLoot((int) AbyssLootPolicy.maxGold(10) + 1, List.of()), 10)).isPresent();
    }
}
