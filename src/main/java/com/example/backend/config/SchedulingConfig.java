package com.example.backend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** 定期実行（@Scheduled）を有効にする。今は深淵の墓標の古い墓標の後片付け（AbyssGraveCleaner）だけ */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
