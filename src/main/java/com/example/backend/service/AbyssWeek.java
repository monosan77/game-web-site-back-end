package com.example.backend.service;

/**
 * 深淵の墓標の「今週の深淵」の番号。日本時間の月曜0時で切り替わる（front-end の weekNow() と同じ式）。
 * 1970-01-04T15:00Z（日本時間 1970-01-05 月曜0時）からの週の数
 */
public final class AbyssWeek {

    static final long WEEK0_MILLIS = 313_200_000L;
    static final long WEEK_MILLIS = 604_800_000L;

    private AbyssWeek() {
    }

    public static int at(long epochMillis) {
        return (int) Math.floorDiv(epochMillis - WEEK0_MILLIS, WEEK_MILLIS);
    }

    public static int current() {
        return at(System.currentTimeMillis());
    }
}
