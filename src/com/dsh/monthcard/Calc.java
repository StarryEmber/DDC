package com.dsh.monthcard;

import java.util.List;
import java.util.TimeZone;

/**
 * 纯计算，不碰 Android，方便在电脑上单独跑测试。
 * 日期统一用 "本地时间从 1970 年起的第几天" 表示。
 */
public final class Calc {

    private Calc() {
    }

    public static long epochDay(long millis) {
        long off = TimeZone.getDefault().getOffset(millis);
        long v = millis + off;
        long d = v / 86400000L;
        if (v < 0 && v % 86400000L != 0) d--;
        return d;
    }

    public static long left(long expiryDay, long today) {
        return expiryDay - today + 1;
    }

    /** 连续领了几天：今天领了从今天算，没领就从昨天算 */
    public static int streak(List<Long> done, long today) {
        int s = 0;
        long d = done.contains(Long.valueOf(today)) ? today : today - 1;
        while (done.contains(Long.valueOf(d)) && s < 400) {
            s++;
            d--;
        }
        return s;
    }

    /** 从开始那天到今天之前，没领的天数 */
    public static int missed(List<Long> done, long startDay, long today) {
        int m = 0;
        long from = Math.max(startDay, today - 200);
        for (long d = from; d < today; d++) {
            if (!done.contains(Long.valueOf(d))) m++;
        }
        return m;
    }
}
