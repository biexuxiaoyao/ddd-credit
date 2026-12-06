package com.example.credit.infrastructure.concurrence.ratelimit;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 令牌桶测试：注入时钟确定性验证。 */
class TokenBucketRateLimiterTest {

    @Test
    void 桶容量内可以获取令牌_超过容量被限流() {
        AtomicLong now = new AtomicLong(0);
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(5, 1, now::get);
        for (int i = 0; i < 5; i++) {
            assertTrue(limiter.tryAcquire("k", 1));
        }
        assertFalse(limiter.tryAcquire("k", 1));
    }

    @Test
    void 令牌随时间按速率补充() {
        AtomicLong now = new AtomicLong(0);
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(5, 1, now::get);
        for (int i = 0; i < 5; i++) {
            limiter.tryAcquire("k", 1);
        }
        assertFalse(limiter.tryAcquire("k", 1));
        now.addAndGet(1_000_000_000L); // 拨快 1 秒
        assertTrue(limiter.tryAcquire("k", 1));
        now.addAndGet(5_000_000_000L); // 再拨快 5 秒
        for (int i = 0; i < 5; i++) {
            assertTrue(limiter.tryAcquire("k", 1));
        }
        assertFalse(limiter.tryAcquire("k", 1));
    }

    @Test
    void 一次获取多个令牌() {
        AtomicLong now = new AtomicLong(0);
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(5, 1, now::get);
        assertTrue(limiter.tryAcquire("k", 3));
        assertFalse(limiter.tryAcquire("k", 3));
        assertTrue(limiter.tryAcquire("k", 2));
        assertFalse(limiter.tryAcquire("k", 1));
    }
}
