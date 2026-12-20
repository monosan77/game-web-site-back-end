package com.example.backend.service;

import com.example.backend.dto.abyss.AbyssLoot;
import com.example.backend.dto.abyss.AbyssWeapon;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * 深淵の墓標の遺品が「ありえる範囲」かを確かめる（doc-repo/03-api/api-design.md「遺品の確かめ方」）。
 * 武器はブラウザで作るため、改造した武器をほかの人に渡せないよう、作り方（front-end の engine.ts の
 * makeWeapon・rollAff・enhance）から外れていないかを見る。front-end の作り方を変えたら、ここも合わせる
 */
@Component
public class AbyssLootPolicy {

    // 墓標に入れられる武器の数
    static final int MAX_WEAPONS = 60;
    static final int MAX_ENHANCE = 10;
    static final int MAX_ENGRAVINGS = 3;
    // 拾ったときの攻撃力の上限に使う階（今ある最も深い階より深めにしておく）
    static final int ATK_FLOOR = 100;

    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{1,40}");

    // 型ごとの基本の攻撃力と名前
    private static final Map<String, Double> TYPE_BASE = Map.of("sword", 3.0, "spear", 3.0, "bow", 2.4);
    private static final Map<String, String> TYPE_NAME = Map.of("sword", "剣", "spear", "槍", "bow", "弓");
    // レア度ごとの攻撃力の倍率と、強化の費用のもと（ENH_BASE）
    private static final double[] RARITY_ATK = {1, 1.12, 1.25, 1.42, 1.6};
    private static final int[] ENHANCE_BASE = {20, 30, 50, 80, 120};
    // 名前の頭（拾った階で決まる）
    private static final List<String> NAME_PREFIXES = List.of("錆びた", "鉄の", "鋼の", "銀の", "黒鉄の");

    // 付加効果の値の上限（AFX の r の大きいほう）。int のものは別に扱う
    private static final Map<String, Integer> AFFIX_MAX = Map.ofEntries(
            Map.entry("atkP", 16), Map.entry("spd", 18), Map.entry("crit", 14), Map.entry("move", 12),
            Map.entry("gold", 30), Map.entry("leech", 9), Map.entry("light", 25), Map.entry("knock", 50),
            Map.entry("slay", 60), Map.entry("ifr", 40), Map.entry("hp", 2), Map.entry("guard", 1));
    // エリアの数（特効の相手）
    private static final int AREAS = 5;

    // 刻印の値の上限（ENGR の max）
    private static final Map<String, Integer> ENGRAVING_MAX = Map.ofEntries(
            Map.entry("atkP", 40), Map.entry("move", 30), Map.entry("crit", 25), Map.entry("critD", 120),
            Map.entry("boss", 60), Map.entry("first", 150), Map.entry("finish", 120), Map.entry("fury", 20),
            Map.entry("dash", 45), Map.entry("kheal", 20), Map.entry("follow", 40), Map.entry("thunder", 30),
            Map.entry("poison", 70), Map.entry("slow", 70), Map.entry("weak", 50), Map.entry("stun", 20),
            Map.entry("burst", 80), Map.entry("ward", 20));

    // 伝説のスキルと、その名前。double は弓に付かず、pierce は弓だけ
    private static final Map<String, String> SKILL_NAME = Map.of(
            "fire", "残り火", "chain", "雷鳴", "double", "双牙", "pierce", "一筋", "grave", "弔い");

    /** 外れていれば、その理由を返す。ありえる範囲なら空 */
    public Optional<String> violation(AbyssLoot loot, int floor) {
        if (loot == null) {
            return Optional.empty();
        }
        int gold = loot.gold() == null ? 0 : loot.gold();
        if (gold < 0 || gold > maxGold(floor)) {
            return Optional.of("金が多すぎる: " + gold);
        }
        List<AbyssWeapon> weapons = loot.weapons() == null ? List.of() : loot.weapons();
        if (weapons.size() > MAX_WEAPONS) {
            return Optional.of("武器が多すぎる: " + weapons.size());
        }
        for (AbyssWeapon w : weapons) {
            Optional<String> v = weaponViolation(w);
            if (v.isPresent()) {
                return Optional.of(v.get() + "（" + (w == null ? "null" : w.id()) + "）");
            }
        }
        return Optional.empty();
    }

    /** その階まで潜って拾える金の、多めの見積もり（front-end の gf(n) を使う） */
    static long maxGold(int floor) {
        double gf = (1 + 0.15 * (floor - 1)) * 0.6;
        return 1000 + Math.round(400 * floor * gf);
    }

    private Optional<String> weaponViolation(AbyssWeapon w) {
        if (w == null || w.id() == null || !ID.matcher(w.id()).matches()) {
            return Optional.of("id が正しくない");
        }
        if (w.type() == null || !TYPE_BASE.containsKey(w.type())) {
            return Optional.of("型が正しくない");
        }
        if (w.rar() == null || w.rar() < 0 || w.rar() > 4) {
            return Optional.of("レア度が正しくない");
        }
        int rar = w.rar();
        int lv = w.lv() == null ? 0 : w.lv();
        if (lv < 0 || lv > MAX_ENHANCE) {
            return Optional.of("強化の段が正しくない");
        }
        long pickMax = Math.round(TYPE_BASE.get(w.type()) * (1 + ATK_FLOOR * 0.12) * RARITY_ATK[rar] * 1.15);
        // 強化1回で最大12%、大成功で2回分上がる
        double atkMax = pickMax * Math.pow(1.12, 2 * lv) + 2 * lv;
        if (w.atk() == null || w.atk() < 1 || w.atk() > atkMax) {
            return Optional.of("攻撃力が正しくない: " + w.atk());
        }
        if (w.ea() != null && (w.ea() < 0 || w.ea() >= w.atk())) {
            return Optional.of("強化で上がった攻撃力が正しくない");
        }
        Optional<String> aff = affixViolation(w.aff(), rar);
        if (aff.isPresent()) {
            return aff;
        }
        Optional<String> en = engravingViolation(w.en(), lv);
        if (en.isPresent()) {
            return en;
        }
        if (w.name() == null || !allowedNames(w).contains(w.name())) {
            return Optional.of("名前かスキルが正しくない: " + w.name());
        }
        if (w.value() == null || w.value() < 1 || w.value() > maxValue(pickMax, rar, lv)) {
            return Optional.of("売値が正しくない: " + w.value());
        }
        return Optional.empty();
    }

    private Optional<String> affixViolation(List<AbyssWeapon.Affix> aff, int rar) {
        List<AbyssWeapon.Affix> list = aff == null ? List.of() : aff;
        if (list.size() > Math.min(3, rar)) {
            return Optional.of("付加効果が多すぎる");
        }
        Set<String> seen = new HashSet<>();
        for (AbyssWeapon.Affix f : list) {
            if (f == null || f.k() == null || !AFFIX_MAX.containsKey(f.k()) || !seen.add(f.k())) {
                return Optional.of("付加効果の種類が正しくない");
            }
            int max = switch (f.k()) {
                case "hp" -> rar >= 3 ? 2 : 1;
                case "guard" -> 1;
                default -> (int) Math.ceil(AFFIX_MAX.get(f.k()) * (1 + rar * 0.15));
            };
            if (f.v() == null || f.v() < 1 || f.v() > max) {
                return Optional.of("付加効果の値が正しくない: " + f.k() + "=" + f.v());
            }
            boolean slay = f.k().equals("slay");
            if (slay ? f.a() == null || f.a() < 0 || f.a() >= AREAS : f.a() != null) {
                return Optional.of("特効の相手が正しくない");
            }
        }
        return Optional.empty();
    }

    private Optional<String> engravingViolation(List<AbyssWeapon.Engraving> en, int lv) {
        List<AbyssWeapon.Engraving> list = en == null ? List.of() : en;
        if (list.size() > MAX_ENGRAVINGS || (lv == 0 && !list.isEmpty())) {
            return Optional.of("刻印が多すぎる");
        }
        Set<String> seen = new HashSet<>();
        for (AbyssWeapon.Engraving f : list) {
            if (f == null || f.k() == null || !ENGRAVING_MAX.containsKey(f.k()) || !seen.add(f.k())) {
                return Optional.of("刻印の種類が正しくない");
            }
            if (f.v() == null || f.v() < 1 || f.v() > ENGRAVING_MAX.get(f.k())) {
                return Optional.of("刻印の値が正しくない: " + f.k() + "=" + f.v());
            }
        }
        return Optional.empty();
    }

    /**
     * 武器が持てる名前。伝説は「剣「残り火」」のようにスキルで決まる（スキルが型に合わなければ名前はない）。
     * 伝説でない武器はスキルを持たず、名前は「鋼の剣」のように頭（拾った階で決まる）と型の名前
     */
    private Set<String> allowedNames(AbyssWeapon w) {
        String type = TYPE_NAME.get(w.type());
        String skill = w.skill();
        if (w.rar() == 4) {
            boolean fits = skill != null && SKILL_NAME.containsKey(skill)
                    && !(skill.equals("double") && w.type().equals("bow"))
                    && !(skill.equals("pierce") && !w.type().equals("bow"));
            return fits ? Set.of(type + "「" + SKILL_NAME.get(skill) + "」") : Set.of();
        }
        if (skill != null) {
            return Set.of();
        }
        Set<String> names = new HashSet<>();
        for (String prefix : NAME_PREFIXES) {
            names.add(prefix + type);
        }
        return names;
    }

    /** 売値の上限。拾ったとき（攻撃力・付加効果の数・レア度で決まる）と、強化ごとに足される分 */
    private static long maxValue(long pickMax, int rar, int lv) {
        double value = (pickMax * 4 + 3 * 10) * (1 + rar * 0.8) * 0.5;
        for (int l = 0; l < lv; l++) {
            value += Math.round(ENHANCE_BASE[rar] * Math.pow(1.3, l) * 0.3);
        }
        return Math.round(value) + 1;
    }
}
