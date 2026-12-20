package com.example.backend.service;

import com.example.backend.exception.BusinessException;
import com.example.backend.exception.ErrorCode;
import com.example.backend.security.AttemptCounter;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 深淵の墓標の送信の回数の制限（doc-repo/03-api/api-design.md「Abyss API」）。超えたら 429。
 * 回数はメモリに持つ（AttemptCounter）。同じ回線の家族・学校でも引っかからないよう、IP アドレスは1人分より多めにする
 */
@Component
public class AbyssGuard {

    private static final Logger log = LoggerFactory.getLogger(AbyssGuard.class);

    private final Limit namePerPlayer = new Limit("名前", 10, Duration.ofHours(1));
    private final Limit namePerIp = new Limit("名前（IP）", 60, Duration.ofHours(1));
    private final Limit gravePerPlayer = new Limit("墓標", 30, Duration.ofHours(1));
    private final Limit gravePerIp = new Limit("墓標（IP）", 120, Duration.ofHours(1));
    private final Limit takePerPlayer = new Limit("遺品", 60, Duration.ofMinutes(1));
    private final Limit savePerUser = new Limit("進み具合", 30, Duration.ofMinutes(1));

    public void checkName(UUID playerId, Optional<String> clientIp) {
        namePerPlayer.check(playerId.toString());
        clientIp.ifPresent(namePerIp::check);
    }

    public void checkGrave(UUID playerId, Optional<String> clientIp) {
        gravePerPlayer.check(playerId.toString());
        clientIp.ifPresent(gravePerIp::check);
    }

    public void checkTake(UUID playerId) {
        takePerPlayer.check(playerId.toString());
    }

    public void checkSave(UUID userId) {
        savePerUser.check(userId.toString());
    }

    /** すべての回数を消す（テスト用） */
    public void clear() {
        for (Limit limit : new Limit[] {namePerPlayer, namePerIp, gravePerPlayer, gravePerIp, takePerPlayer, savePerUser}) {
            limit.counter.clear();
        }
    }

    private static final class Limit {

        private final String label;
        private final int max;
        private final AttemptCounter counter;

        Limit(String label, int max, Duration window) {
            this.label = label;
            this.max = max;
            this.counter = new AttemptCounter(window);
        }

        void check(String key) {
            if (counter.increment(key) > max) {
                log.warn("深淵の墓標の送信の回数の上限を超えた（{}）: key={}", label, key);
                throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS);
            }
        }
    }
}
