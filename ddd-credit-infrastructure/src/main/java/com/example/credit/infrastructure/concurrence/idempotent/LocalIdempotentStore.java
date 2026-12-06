package com.example.credit.infrastructure.concurrence.idempotent;

import com.example.credit.application.concurrence.IdempotentGuard;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

/** 本地幂等存储（演示）：PROCESSING/COMPLETED + TTL；生产用 DB 唯一索引或 Redis。 */
public class LocalIdempotentStore implements IdempotentGuard {

    private record Entry(String status, long expireAtMillis) {
    }

    private static final String PROCESSING = "PROCESSING";
    private static final String COMPLETED = "COMPLETED";

    private final ConcurrentHashMap<String, Entry> store = new ConcurrentHashMap<>();
    private final Duration ttl;

    public LocalIdempotentStore() {
        this(Duration.ofMinutes(10));
    }

    public LocalIdempotentStore(Duration ttl) {
        this.ttl = ttl;
    }

    @Override
    public boolean tryBegin(String key) {
        Entry entry = new Entry(PROCESSING, System.currentTimeMillis() + ttl.toMillis());
        return store.putIfAbsent(key, entry) == null;
    }

    @Override
    public void complete(String key) {
        store.computeIfPresent(key, (k, v) -> new Entry(COMPLETED, v.expireAtMillis()));
    }

    @Override
    public void fail(String key) {
        store.remove(key);
    }
}
