package com.example.credit.infrastructure.concurrence.ratelimit;

import com.example.credit.application.concurrence.RateLimiter;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

/**
 * 滑动窗口限流（分桶计数）：
 * 1. 每秒一个桶，桶值打包为 (second << 20 | count) 存进 AtomicLong——一次 CAS 同时更新"桶时间+计数"；
 * 2. 判断限额时累加窗口内所有"新鲜桶"，旧桶自然过期（懒清理，无需后台线程）；
 * 3. 相比固定窗口，避免了窗口边界 2 倍突刺问题。
 *
 * 注意：单机内存实现；分布式限流用 Redis ZSET/RedisCell 或网关层（见高并发手册）。
 */
public class SlidingWindowRateLimiter implements RateLimiter {

    private final int windowSeconds;
    private final int limit;
    private final LongSupplier secondClock;
    private final ConcurrentHashMap<String, AtomicLong[]> windows = new ConcurrentHashMap<>();

    public SlidingWindowRateLimiter(int windowSeconds, int limit) {
        this(windowSeconds, limit, System::currentTimeMillis);
    }

    public SlidingWindowRateLimiter(int windowSeconds, int limit, LongSupplier secondClock) {
        this.windowSeconds = windowSeconds;
        this.limit = limit;
        this.secondClock = secondClock;
    }

    @Override
    public boolean tryAcquire(String key, int permits) {
        AtomicLong[] buckets = windows.computeIfAbsent(key, k -> {
            AtomicLong[] arr = new AtomicLong[windowSeconds];
            for (int i = 0; i < windowSeconds; i++) {
                arr[i] = new AtomicLong();
            }
            return arr;
        });
        while (true) {
            long sec = secondClock.getAsLong();
            long sum = 0;
            for (AtomicLong bucket : buckets) {
                long packed = bucket.get();
                long bucketSecond = packed >>> 20;
                if (bucketSecond > sec - windowSeconds && bucketSecond <= sec) {
                    sum += packed & 0xFFFFF;
                }
            }
            if (sum + permits > limit) {
                return false;
            }
            int idx = (int) (sec % windowSeconds);
            AtomicLong target = buckets[idx];
            long packed = target.get();
            long bucketSecond = packed >>> 20;
            long newPacked = (bucketSecond == sec)
                    ? (sec << 20) | Math.min((packed & 0xFFFFF) + permits, 0xFFFFF)
                    : (sec << 20) | permits;
            if (target.compareAndSet(packed, newPacked)) {
                return true;
            }
            // CAS 失败重试整个流程（重新统计窗口）
        }
    }
}
