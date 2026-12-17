package com.example.backend.service;

import com.example.backend.entity.Content;
import com.example.backend.exception.BusinessException;
import com.example.backend.exception.ErrorCode;
import com.example.backend.security.AttemptCounter;
import com.example.backend.security.RateLimitProperties;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 不正なスコアへの対策（doc-repo/03-api/api-design.md「不正なスコアへの対策」）。
 * スコアはブラウザで計算して送られるため、実際に遊んだ結果かは確かめられない。手軽な不正だけを防ぐ。
 * <ul>
 *   <li>ゲームごとの上限（contents.max_score）を超えるスコアは登録しない</li>
 *   <li>同じユーザー（ゲストは同じゲストの ID・同じ IP アドレス）のスコアの送信の回数を制限する</li>
 *   <li>怪しいスコア（上限の8割以上・今の1位の2倍超）は登録したうえでログに残す</li>
 * </ul>
 */
@Component
public class ScoreGuard {

    private static final Logger log = LoggerFactory.getLogger(ScoreGuard.class);

    // 上限のこの割合以上のスコアを、怪しいものとしてログに残す
    private static final double SUSPICIOUS_RATIO_OF_MAX = 0.8;
    // 今の1位のこの倍数を超えるスコアを、怪しいものとしてログに残す
    private static final int SUSPICIOUS_TIMES_OF_TOP = 2;

    private final RateLimitProperties properties;
    // キーは player（"user:<id>" / "guest:<id>"）
    private final AttemptCounter submissionsPerPlayer;
    private final AttemptCounter guestSubmissionsPerIp;

    public ScoreGuard(RateLimitProperties properties) {
        this.properties = properties;
        this.submissionsPerPlayer = new AttemptCounter(properties.scorePerUser().window());
        this.guestSubmissionsPerIp = new AttemptCounter(properties.guestScorePerIp().window());
    }

    /** ログインしたユーザーの登録の前に呼ぶ */
    public void check(Content content, UUID userId, int score) {
        checkPlayer(content, "user:" + userId, score);
    }

    /** ゲストの登録の前に呼ぶ。IP アドレスがわからないときは IP アドレスでは数えない */
    public void checkGuest(Content content, UUID guestId, Optional<String> clientIp, int score) {
        if (clientIp.isPresent()
                && guestSubmissionsPerIp.increment(clientIp.get()) > properties.guestScorePerIp().maxAttempts()) {
            log.warn("ゲストのスコアの送信の回数の上限を超えた（IP アドレス）: content={} ip={}", content.getSlug(), clientIp.get());
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS);
        }
        checkPlayer(content, "guest:" + guestId, score);
    }

    /** 送信の回数を超えていれば 429、上限を超えていれば 400 */
    private void checkPlayer(Content content, String player, int score) {
        if (submissionsPerPlayer.increment(player) > properties.scorePerUser().maxAttempts()) {
            log.warn("スコアの送信の回数の上限を超えた: content={} player={}", content.getSlug(), player);
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS);
        }
        Integer maxScore = content.getMaxScore();
        if (maxScore != null && score > maxScore) {
            log.warn("スコアの上限を超えたため登録しない: content={} player={} score={} max={}",
                    content.getSlug(), player, score, maxScore);
            throw new BusinessException(ErrorCode.INVALID_INPUT, "スコアが正しくありません");
        }
    }

    /**
     * 登録するスコアが怪しければログに残す（公開後に不正が増えていないかを見るため）。
     * player は "user:<id>" / "guest:<id>"、topScore は今の1位のスコア
     */
    public void logIfSuspicious(Content content, String player, int score, Optional<Integer> topScore) {
        Integer maxScore = content.getMaxScore();
        boolean nearMax = maxScore != null && score >= maxScore * SUSPICIOUS_RATIO_OF_MAX;
        boolean farAboveTop = topScore.isPresent() && topScore.get() > 0
                && score > (long) topScore.get() * SUSPICIOUS_TIMES_OF_TOP;
        if (nearMax || farAboveTop) {
            log.warn("怪しいスコア（登録はした）: content={} player={} score={} max={} top={}",
                    content.getSlug(), player, score, maxScore, topScore.orElse(null));
        }
    }

    /** すべての回数を消す（テスト用） */
    public void clear() {
        submissionsPerPlayer.clear();
        guestSubmissionsPerIp.clear();
    }
}
