package com.example.backend.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * ログイン・新規登録・スコアの登録の回数の上限（application.yml の rate-limit）。
 * doc-repo/03-api/api-design.md「試行回数の制限」「不正なスコアへの対策」
 */
@ConfigurationProperties(prefix = "rate-limit")
public record RateLimitProperties(
        Limit loginPerIp,
        Limit loginFailuresPerEmail,
        Duration loginLockDuration,
        Limit registerPerIp,
        Limit scorePerUser
) {

    /** window のあいだに maxAttempts 回まで */
    public record Limit(int maxAttempts, Duration window) {
    }
}
