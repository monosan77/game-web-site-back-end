package com.example.backend.service;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 深淵の墓標の古い墓標を、週に1回（日本時間の月曜0時10分）消す（06-games/abyss/README.md 14節）。
 * 失敗しても遊びには影響しない（一覧は今週と先週の分だけを取り出すため）
 */
@Component
@RequiredArgsConstructor
public class AbyssGraveCleaner {

    private static final Logger log = LoggerFactory.getLogger(AbyssGraveCleaner.class);

    private final AbyssGraveService graveService;

    @Scheduled(cron = "0 10 0 * * MON", zone = "Asia/Tokyo")
    public void clean() {
        int deleted = graveService.deleteOld();
        log.info("深淵の墓標の古い墓標を消した: {} 件", deleted);
    }
}
