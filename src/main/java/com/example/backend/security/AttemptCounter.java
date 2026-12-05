package com.example.backend.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * キーごとの試行回数を、最初の試行から window のあいだ数える（時間が過ぎたら自動で消えて数え直す）。
 * 回数はメモリに持つため、back-end のタスクごとに別々に数える（タスクは1つの前提）。
 */
public class AttemptCounter {

    // 攻撃でキーが大量に作られてもメモリを使い切らないよう、件数に上限を設ける（古いものから捨てる）
    private static final long MAX_KEYS = 100_000;

    private final Cache<String, AtomicInteger> counts;

    public AttemptCounter(Duration window) {
        // 回数は AtomicInteger をその場で増やし、キャッシュへの書き込みは最初の1回だけにする。
        // そのため期限は最初の試行から数える（試行のたびに延びない）
        this.counts = Caffeine.newBuilder()
                .expireAfterWrite(window)
                .maximumSize(MAX_KEYS)
                .build();
    }

    /** 1回数えて、数えたあとの回数を返す */
    public int increment(String key) {
        return counts.get(key, k -> new AtomicInteger()).incrementAndGet();
    }

    public int count(String key) {
        AtomicInteger count = counts.getIfPresent(key);
        return count == null ? 0 : count.get();
    }

    public void reset(String key) {
        counts.invalidate(key);
    }

    public void clear() {
        counts.invalidateAll();
    }
}
