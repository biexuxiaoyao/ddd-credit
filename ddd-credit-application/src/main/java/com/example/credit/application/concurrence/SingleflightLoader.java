package com.example.credit.application.concurrence;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/**
 * Singleflight（请求合并）——【缓存击穿】治理：
 * 热点 key 过期瞬间，N 个线程同时回源 DB。本组件保证同一 key 任意时刻只有
 * 一个线程真正加载，其余线程共享这次加载的结果。
 *
 * JUC 知识点：ConcurrentHashMap.putIfAbsent 抢占 + CompletableFuture 共享结果；
 * 失败传播：首加载者异常，所有等待者收到同一异常（快速失败，不放大 DB 压力）。
 */
public class SingleflightLoader<K, V> {

    private final ConcurrentHashMap<K, CompletableFuture<V>> inflight = new ConcurrentHashMap<>();
    private final AtomicLong loadCount = new AtomicLong();

    public V load(K key, Supplier<V> loader) {
        CompletableFuture<V> future = new CompletableFuture<>();
        CompletableFuture<V> existing = inflight.putIfAbsent(key, future);
        if (existing != null) {
            // 已有加载者在跑：等待并共享其结果
            return existing.join();
        }
        try {
            V value = loader.get();
            loadCount.incrementAndGet();
            future.complete(value);
            return value;
        } catch (RuntimeException e) {
            future.completeExceptionally(e);
            throw e;
        } finally {
            inflight.remove(key, future);
        }
    }

    /** 真实回源次数（供测试断言"只加载一次"）。 */
    public long getLoadCount() {
        return loadCount.get();
    }
}
