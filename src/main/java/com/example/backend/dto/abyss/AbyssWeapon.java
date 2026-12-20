package com.example.backend.dto.abyss;

import java.util.List;

/**
 * 深淵の墓標の武器（front-end の武器と同じ形）。墓標の遺品として受け取り、拾った人にそのまま返す。
 * aff は付加効果、en は刻印、lv は強化の段、ea は強化で上がった攻撃力。lv・ea・en は強化していなければ null
 */
public record AbyssWeapon(
        String id,
        String type,
        Integer rar,
        Integer atk,
        List<Affix> aff,
        List<Engraving> en,
        Integer lv,
        Integer ea,
        String skill,
        String name,
        Integer value
) {

    /** 付加効果。a は「特効」の相手のエリア（0〜4）で、ほかは null */
    public record Affix(String k, Integer v, Integer a) {
    }

    /** 刻印 */
    public record Engraving(String k, Integer v) {
    }
}
