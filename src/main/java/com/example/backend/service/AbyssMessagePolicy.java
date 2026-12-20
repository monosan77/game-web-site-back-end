package com.example.backend.service;

import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * 深淵の墓標の墓標に刻む一言。定型文3つを全角の空白でつないだもので、自由な文字は入れさせない。
 * 言葉は front-end の engine.ts の MA・MB・MC と、拠点で買う言葉の組（WORDS）。front-end で言葉を足したら、ここにも足す
 */
@Component
public class AbyssMessagePolicy {

    static final String SEPARATOR = "　";
    /** 使えない言葉が入っていたときに刻む一言 */
    static final String FALLBACK = "……";

    private static final List<Set<String>> WORDS = List.of(
            Set.of("この先", "右の部屋", "階段の前", "この部屋", "ここ", "奥の通路",
                    "左の部屋", "宝箱の横", "水辺", "溶岩の先",
                    "今日も", "あの日", "最後に",
                    "闇の底", "氷の聖堂", "深淵"),
            Set.of("強い敵", "骸骨", "コウモリの群れ", "スライム", "行き止まり", "お宝", "回復薬", "罠", "溶岩", "宝箱",
                    "氷の床", "影", "裂け目",
                    "近道", "ボス", "中ボス", "隠し部屋",
                    "油断", "欲張り", "いい武器", "仲間",
                    "深淵の眼", "影の騎士", "光"),
            Set.of("注意", "あり", "逃げろ", "がんばれ", "戻れ", "最高", "無理",
                    "急げ", "おすすめ", "ひとりで行くな",
                    "ありがとう", "悔しい", "また来る", "笑ってくれ",
                    "見るな", "信じろ", "眠れ"));

    // 墓標の形（front-end の GRAVES）。ほかは石の墓標にする
    private static final Set<String> STYLES = Set.of("stone", "cross", "blade", "crystal");
    static final String DEFAULT_STYLE = "stone";

    /** 使える言葉だけでできていればそのまま、そうでなければ「……」 */
    public String message(String raw) {
        if (raw == null) {
            return FALLBACK;
        }
        String[] parts = raw.split(SEPARATOR, -1);
        if (parts.length != WORDS.size()) {
            return FALLBACK;
        }
        for (int i = 0; i < parts.length; i++) {
            if (!WORDS.get(i).contains(parts[i])) {
                return FALLBACK;
            }
        }
        return raw;
    }

    public String style(String raw) {
        return raw != null && STYLES.contains(raw) ? raw : DEFAULT_STYLE;
    }
}
