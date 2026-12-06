package com.example.credit.application.concurrence;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

/**
 * TTL 工具——【缓存雪崩】治理：大批 key 同时过期会造成 DB 瞬时压力。
 * 给基础 TTL 叠加随机抖动（0~30%），把过期时间打散。
 */
public final class CacheTtls {

    private CacheTtls() {
    }

    public static Duration withJitter(Duration base) {
        long extra = (long) (base.toMillis() * ThreadLocalRandom.current().nextDouble(0, 0.3));
        return base.plusMillis(extra);
    }
}
