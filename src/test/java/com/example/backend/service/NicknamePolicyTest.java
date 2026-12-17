package com.example.backend.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NicknamePolicyTest {

    private final NicknamePolicy policy = new NicknamePolicy();

    @ParameterizedTest
    @ValueSource(strings = {
            // ふつうの名前
            "アリス", "たろう", "Taro", "ピコ太郎", "ゲスト12345", "ｶﾀｶﾅ", "😀ねこ😀", "👨‍👩‍👧家族",
            // 使えない言葉を一部に含むが、別の言葉（完全一致の言葉は、名前全体・単語として同じときだけ弾く）
            "skill", "Kinoshita", "かたわら", "たいまつ", "ちびっこ", "おしゃれ", "えっちゃん", "やくそく",
            "Dickens", "classic", "ふじさつき", "ちしょう", "スタッフロール好き", "Sussex",
            // 記号だけ
            "★☆★",
    })
    void 使える名前(String name) {
        assertThat(policy.isAllowed(name)).as(name).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            // 不適切な言葉（日本語）
            "まんこ", "ちんこ太郎", "せっくす", "死ね", "しね", "ばか", "きちがい", "ころす",
            // 表記を変えたもの（カタカナ・半角・全角・空白や記号・伸ばし棒を挟む）
            "マンコ", "ﾁﾝｺ", "ち ん こ", "ち・ん・こ", "セッ★クス", "バーカ", "ば か",
            // 不適切な言葉（英語）と、数字・記号で見立てたもの
            "fuck", "FUCK", "ｆｕｃｋ", "f u c k", "fuck_you", "f*ck", "sh1t", "d1ck", "big dick", "b1tch", "nigger",
            // 運営・公式になりすます
            "運営", "ピコプラ公式", "admin", "Administrator", "管理人です", "staff", "GM",
            // URL・メールアドレス・SNS のアカウント名・電話番号
            "http://example.com", "www.example", "example.com", "a@b.jp", "@my_account", "09012345678",
            // 見えない文字・制御文字
            "あ\u200Bい", "abc\u202E", "\u3164",
    })
    void 使えない名前(String name) {
        assertThat(policy.isAllowed(name)).as(name).isFalse();
    }
}
