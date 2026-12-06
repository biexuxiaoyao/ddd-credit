package com.example.credit.infrastructure.concurrence.ratelimit;

import com.example.credit.application.concurrence.RateLimiter;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.LongSupplier;

/**
 * 令牌桶限流（CAS 无锁实现）——JUC 知识点密集：
 * 1. 惰性补充令牌：不是起线程定时补充，而是每次获取时按流逝时间"补差价"（省线程、精度高）；
 * 2. AtomicReference<State> + CAS 循环：无锁更新 (剩余令牌, 上次补充时间) 二元组；
 * 3. 令牌以"微单位"存储，避免浮点误差（long 运算）；
 * 4. 时间源可注入 → 单元测试可以"拨快时钟"，确定性验证限流行为。
 *
 * 生产替代：Resilience4j RateLimiter / Guava RateLimiter / Redis+Lua 分布式限流。
 */
public class TokenBucketRateLimiter implements RateLimiter {

    private static final long MICRO = 1_000_000L;

    private record State(long tokensMicro, long lastNano) {
    }

    private final int capacity;
    private final long refillPerSecond;
    private final LongSupplier nanoClock;
    private final ConcurrentHashMap<String, AtomicReference<State>> buckets = new ConcurrentHashMap<>();

    public TokenBucketRateLimiter(int capacity, int refillPerSecond) {
        this(capacity, refillPerSecond, System::nanoTime);
    }

    public TokenBucketRateLimiter(int capacity, int refillPerSecond, LongSupplier nanoClock) {
        this.capacity = capacity;
        this.refillPerSecond = refillPerSecond;
        this.nanoClock = nanoClock;
    }

    @Override
    public boolean tryAcquire(String key, int permits) {
        if (permits <= 0 || permits > capacity) {
            return false;
        }
        AtomicReference<State> ref = buckets.computeIfAbsent(key,
                k -> new AtomicReference<>(new State(capacity * MICRO, nanoClock.getAsLong())));
        long capacityMicro = capacity * MICRO;
        while (true) {
            long now = nanoClock.getAsLong();
            State cur = ref.get();
            long elapsed = Math.max(0, now - cur.lastNano());
            // 微令牌换算：每纳秒补充 refillPerSecond/1e9 个令牌 = refillPerSecond/1000 微令牌
            long refillMicro = elapsed * refillPerSecond / 1_000L;
            long newTokens = Math.min(capacityMicro, cur.tokensMicro() + refillMicro);
            if (newTokens >= permits * MICRO) {
                if (ref.compareAndSet(cur, new State(newTokens - permits * MICRO, now))) {
                    return true;
                }
            } else if (ref.compareAndSet(cur, new State(newTokens, now))) {
                return false;
            }
            // CAS 失败：有并发更新，重试
        }
    }
}
