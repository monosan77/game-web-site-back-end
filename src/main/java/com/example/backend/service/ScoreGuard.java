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
 *   <li>同じユーザーのスコアの送信の回数を制限する</li>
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
    private final AttemptCounter submissionsPerUser;

    public ScoreGuard(RateLimitProperties properties) {
        this.properties = properties;
        this.submissionsPerUser = new AttemptCounter(properties.scorePerUser().window());
    }

    /** 登録する前に呼ぶ。送信の回数を超えていれば 429、上限を超えていれば 400 */
    public void check(Content content, UUID userId, int score) {
        if (submissionsPerUser.increment(userId.toString()) > properties.scorePerUser().maxAttempts()) {
            log.warn("スコアの送信の回数の上限を超えた: content={} user={}", content.getSlug(), userId);
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS);
        }
        Integer maxScore = content.getMaxScore();
        if (maxScore != null && score > maxScore) {
            log.warn("スコアの上限を超えたため登録しない: content={} user={} score={} max={}",
                    content.getSlug(), userId, score, maxScore);
            throw new BusinessException(ErrorCode.INVALID_INPUT, "スコアが正しくありません");
        }
    }

    /** 登録するスコアが怪しければログに残す（公開後に不正が増えていないかを見るため）。topScore は今の1位のスコア */
    public void logIfSuspicious(Content content, UUID userId, int score, Optional<Integer> topScore) {
        Integer maxScore = content.getMaxScore();
        boolean nearMax = maxScore != null && score >= maxScore * SUSPICIOUS_RATIO_OF_MAX;
        boolean farAboveTop = topScore.isPresent() && topScore.get() > 0
                && score > (long) topScore.get() * SUSPICIOUS_TIMES_OF_TOP;
        if (nearMax || farAboveTop) {
            log.warn("怪しいスコア（登録はした）: content={} user={} score={} max={} top={}",
                    content.getSlug(), userId, score, maxScore, topScore.orElse(null));
        }
    }

    /** すべての回数を消す（テスト用） */
    public void clear() {
        submissionsPerUser.clear();
    }
}
