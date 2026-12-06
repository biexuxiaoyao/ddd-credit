package com.example.credit.infrastructure.concurrence.ratelimit;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 滑动窗口测试。 */
class SlidingWindowRateLimiterTest {

    @Test
    void 窗口内计数超限被拒() {
        AtomicLong sec = new AtomicLong(1000);
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(3, 5, sec::get);
        for (int i = 0; i < 5; i++) {
            assertTrue(limiter.tryAcquire("k", 1));
        }
        assertFalse(limiter.tryAcquire("k", 1));
    }

    @Test
    void 窗口滑出后恢复配额() {
        AtomicLong sec = new AtomicLong(1000);
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(3, 5, sec::get);
        for (int i = 0; i < 5; i++) {
            limiter.tryAcquire("k", 1);
        }
        assertFalse(limiter.tryAcquire("k", 1));
        sec.addAndGet(1); // 旧桶仍在窗口内
        assertFalse(limiter.tryAcquire("k", 1));
        sec.addAndGet(3); // 全部滑出窗口
        assertTrue(limiter.tryAcquire("k", 1));
    }
}
