package com.example.backend.service;

import com.example.backend.exception.BusinessException;
import com.example.backend.exception.ErrorCode;
import com.example.backend.security.AttemptCounter;
import com.example.backend.security.RateLimitProperties;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * ログイン・新規登録の試行回数の制限（doc-repo/03-api/api-design.md「試行回数の制限」）。
 * <ul>
 *   <li>同じ IP アドレスからのログイン・新規登録の回数</li>
 *   <li>同じメールアドレスでのログインの失敗の回数。上限に達したら、一定時間そのメールアドレスでのログインを止める</li>
 * </ul>
 * IP アドレスが分からないとき（X-Client-IP がない）は、IP アドレスでの制限はしない。
 */
@Service
public class LoginRateLimiter {

    private final RateLimitProperties properties;
    private final AttemptCounter loginsPerIp;
    private final AttemptCounter loginFailuresPerEmail;
    private final AttemptCounter registrationsPerIp;
    // ログインを止めているメールアドレス（止めた時点から lock-duration のあいだ）
    private final Cache<String, Boolean> lockedEmails;

    public LoginRateLimiter(RateLimitProperties properties) {
        this.properties = properties;
        this.loginsPerIp = new AttemptCounter(properties.loginPerIp().window());
        this.loginFailuresPerEmail = new AttemptCounter(properties.loginFailuresPerEmail().window());
        this.registrationsPerIp = new AttemptCounter(properties.registerPerIp().window());
        this.lockedEmails = Caffeine.newBuilder()
                .expireAfterWrite(properties.loginLockDuration())
                .maximumSize(100_000)
                .build();
    }

    /** ログインを試す前に呼ぶ。上限を超えていれば 429 */
    public void beforeLogin(Optional<String> clientIp, String email) {
        if (clientIp.isPresent()
                && loginsPerIp.increment(clientIp.get()) > properties.loginPerIp().maxAttempts()) {
            throw tooManyRequests();
        }
        if (lockedEmails.getIfPresent(normalize(email)) != null) {
            throw tooManyRequests();
        }
    }

    public void loginFailed(String email) {
        String key = normalize(email);
        if (loginFailuresPerEmail.increment(key) >= properties.loginFailuresPerEmail().maxAttempts()) {
            lockedEmails.put(key, Boolean.TRUE);
            loginFailuresPerEmail.reset(key);
        }
    }

    public void loginSucceeded(String email) {
        loginFailuresPerEmail.reset(normalize(email));
    }

    /** 新規登録を試す前に呼ぶ。上限を超えていれば 429 */
    public void beforeRegister(Optional<String> clientIp) {
        if (clientIp.isPresent()
                && registrationsPerIp.increment(clientIp.get()) > properties.registerPerIp().maxAttempts()) {
            throw tooManyRequests();
        }
    }

    /** すべての回数を消す（テスト用） */
    public void clear() {
        loginsPerIp.clear();
        loginFailuresPerEmail.clear();
        registrationsPerIp.clear();
        lockedEmails.invalidateAll();
    }

    // 大文字・小文字の違いで別のアドレスとして数えないようにする
    private static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private static BusinessException tooManyRequests() {
        return new BusinessException(ErrorCode.TOO_MANY_REQUESTS);
    }
}
