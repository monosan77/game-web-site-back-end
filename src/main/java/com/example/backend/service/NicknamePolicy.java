package com.example.backend.service;

import com.example.backend.exception.BusinessException;
import com.example.backend.exception.ErrorCode;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * ランキングなどで他の人に見える名前（ニックネーム・ゲストの名前）と自己紹介に、使えない言葉が入っていないかを確かめる
 * （doc-repo/03-api/api-design.md「名前に使えないもの」）。
 * <ul>
 *   <li>不適切な言葉（性的な言葉・排せつの言葉・悪口・差別の言葉など。nickname/ng-words.txt）</li>
 *   <li>運営・公式になりすます言葉（同じファイル）</li>
 *   <li>URL・メールアドレス・SNS のアカウント名・電話番号（宣伝や個人情報の書き込みを防ぐ）</li>
 *   <li>見えない文字・制御文字（名前を見えなくしたり、表示を崩したりできるため）</li>
 * </ul>
 * 言葉は、表記をそろえてから比べる（全角・半角、大文字・小文字、カタカナ・ひらがな、間に挟んだ空白・記号・伸ばし棒、
 * 数字や記号を英字に見立てた書き方）。
 * 自己紹介は文章なので、不適切な言葉と見えない文字だけを確かめる（運営の言葉・URL などは調べない）。
 * どの言葉に当たったかは、言い換えて抜けられないよう利用者に伝えない。
 */
@Component
public class NicknamePolicy {

    static final String REJECTED_MESSAGE = "この名前は使えません。別の名前にしてください";

    static final String REJECTED_BIO_MESSAGE = "自己紹介に使えない言葉が入っています。書き直してください";

    private static final String WORDS_FILE = "nickname/ng-words.txt";

    // 比べる前に除く文字（空白・句読点・記号・伸ばし棒・波線・絵文字をつなぐ文字）
    private static final Pattern SEPARATORS = Pattern.compile("[\\p{Z}\\s\\p{P}\\p{S}ー〜\\x{200D}]+");
    // 名前を区切る文字（空白・句読点）。区切ったかたまりごとに、完全一致の言葉と比べる
    private static final Pattern WORD_BREAKS = Pattern.compile("[\\p{Z}\\s\\p{P}]+");
    // 文章の切れ目（読点・句点・改行・かっこなど）。「うん、これ」のように、切れ目をまたいだ並びを言葉と間違えないように分ける
    private static final Pattern SENTENCE_BREAKS = Pattern.compile("[、。，．,.!?;:\\r\\n「」『』()\\[\\]【】]+");
    // 英字のひとかたまり（単語）。英字以外で区切る
    private static final Pattern NON_LATIN = Pattern.compile("[^a-z]+");

    private static final Pattern URL = Pattern.compile(
            "https?|www\\.|\\.(com|net|org|jp|io|xyz|info|me|co|tv|gg|ly|link|site|online|app|top|biz|shop)(\\W|$)");
    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+\\.[\\w.]+");
    private static final Pattern SNS_HANDLE = Pattern.compile("@[\\w.]{3,}");
    // 電話番号（数字が10個以上）
    private static final int MAX_DIGITS = 9;

    // 💩 は記号として除かれ、言葉では見つからないため別に調べる
    private static final int POOP_EMOJI = 0x1F4A9;

    private final List<String> containedWords = new ArrayList<>();
    private final Set<String> exactWords = new HashSet<>();
    // 自己紹介で調べる言葉（上の2つから、文章では普通に使う言葉を除いたもの）
    private final List<String> bioContainedWords = new ArrayList<>();
    private final Set<String> bioExactWords = new HashSet<>();
    // 使えない言葉を一部に含むが、使ってよい言葉
    private final List<String> allowedWords = new ArrayList<>();

    public NicknamePolicy() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource(WORDS_FILE).getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String word = line.strip();
                if (word.isEmpty() || word.startsWith("#")) {
                    continue;
                }
                if (word.startsWith("-")) {
                    allowedWords.add(compact(word));
                    continue;
                }
                boolean nameOnly = word.startsWith("~");
                String rest = nameOnly ? word.substring(1) : word;
                boolean exact = rest.startsWith("=");
                String compacted = compact(rest);
                (exact ? exactWords : containedWords).add(compacted);
                if (!nameOnly) {
                    (exact ? bioExactWords : bioContainedWords).add(compacted);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(WORDS_FILE + " を読めない", e);
        }
    }

    /** 使えない名前なら 400（INVALID_INPUT）。name は前後の空白を除いたもの */
    public void check(String name) {
        if (!isAllowed(name)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, REJECTED_MESSAGE);
        }
    }

    /** 使えない自己紹介なら 400（INVALID_INPUT） */
    public void checkBio(String bio) {
        if (!isAllowedBio(bio)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, REJECTED_BIO_MESSAGE);
        }
    }

    boolean isAllowedBio(String bio) {
        // 改行とタブは文章で普通に使う
        if (bio.codePoints().anyMatch(cp -> cp == POOP_EMOJI
                || (isInvisible(cp) && cp != '\n' && cp != '\r' && cp != '\t'))) {
            return false;
        }
        for (String sentence : SENTENCE_BREAKS.split(unify(bio))) {
            String compacted = compact(sentence);
            // 英字の言葉は単語の中だけで探す（空白を除いてつなぐと、「happen is」などを間違えて弾くため）
            String[] latinWords = NON_LATIN.split(deLeet(sentence));
            for (String word : bioContainedWords) {
                if (isLatin(word)
                        ? Arrays.stream(latinWords).anyMatch(latin -> latin.contains(word))
                        : containsWord(compacted, word)) {
                    return false;
                }
            }
            if (bioExactWords.contains(compacted) || hasExactWord(sentence, bioExactWords)) {
                return false;
            }
        }
        return true;
    }

    boolean isAllowed(String name) {
        if (name.codePoints().anyMatch(cp -> cp == POOP_EMOJI || isInvisible(cp))) {
            return false;
        }
        String normalized = Normalizer.normalize(name, Normalizer.Form.NFKC).toLowerCase();
        if (URL.matcher(normalized).find() || EMAIL.matcher(normalized).find()
                || SNS_HANDLE.matcher(normalized).find()
                || normalized.chars().filter(Character::isDigit).count() > MAX_DIGITS) {
            return false;
        }

        String compacted = compact(name);
        if (compacted.isEmpty()) {
            // 記号だけの名前は、言葉では確かめられないためそのまま使える
            return true;
        }
        if (exactWords.contains(compacted) || containedWords.stream().anyMatch(word -> containsWord(compacted, word))) {
            return false;
        }
        return !hasExactWord(unify(name), exactWords);
    }

    /** 空白・記号で区切ったかたまりと、英字の単語のどれかが、完全一致の言葉と同じか（unified は unify したもの） */
    private static boolean hasExactWord(String unified, Set<String> words) {
        for (String part : WORD_BREAKS.split(unified)) {
            if (words.contains(compact(part))) {
                return true;
            }
        }
        for (String word : NON_LATIN.split(deLeet(unified))) {
            if (words.contains(word)) {
                return true;
            }
        }
        return false;
    }

    /** text に word が含まれるか。使ってよい言葉（「うんちく」など）の中に収まっている分は数えない */
    private boolean containsWord(String text, String word) {
        for (int at = text.indexOf(word); at >= 0; at = text.indexOf(word, at + 1)) {
            if (!isInsideAllowedWord(text, at, at + word.length())) {
                return true;
            }
        }
        return false;
    }

    private boolean isInsideAllowedWord(String text, int start, int end) {
        for (String allowed : allowedWords) {
            for (int from = Math.max(0, end - allowed.length()); from <= start; from++) {
                if (text.startsWith(allowed, from)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isLatin(String word) {
        return word.chars().allMatch(c -> c >= 'a' && c <= 'z');
    }

    /** 表記をそろえ、空白・記号を除く（比べるときの形） */
    static String compact(String text) {
        return SEPARATORS.matcher(deLeet(unify(text))).replaceAll("");
    }

    /** 全角・半角をそろえ、小文字にし、カタカナをひらがなにする */
    private static String unify(String text) {
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFKC).toLowerCase();
        StringBuilder sb = new StringBuilder(normalized.length());
        normalized.codePoints().forEach(cp -> {
            // ァ（U+30A1）〜ヶ（U+30F6）を、ぁ（U+3041）〜ゖ（U+3096）へ
            sb.appendCodePoint(cp >= 0x30A1 && cp <= 0x30F6 ? cp - 0x60 : cp);
        });
        return sb.toString();
    }

    /** 数字・記号を英字に見立てた書き方（f*ck の * は記号として除かれる）を戻す */
    private static String deLeet(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        text.codePoints().forEach(cp -> sb.appendCodePoint(switch (cp) {
            case '0' -> 'o';
            case '1', '!', '|' -> 'i';
            case '3' -> 'e';
            case '4', '@' -> 'a';
            case '5', '$' -> 's';
            case '7', '+' -> 't';
            default -> cp;
        }));
        return sb.toString();
    }

    /** 見えない文字（ゼロ幅の文字・向きを変える文字など）・制御文字 */
    private static boolean isInvisible(int cp) {
        if (cp == 0x200D) {
            // 絵文字をつなぐ文字（👨‍👩‍👧 など）は使える。比べるときは除く
            return false;
        }
        int type = Character.getType(cp);
        return type == Character.FORMAT || type == Character.CONTROL || type == Character.PRIVATE_USE
                || type == Character.UNASSIGNED || cp == 0x3164 || cp == 0x115F || cp == 0x1160 || cp == 0xFFA0;
    }
}
