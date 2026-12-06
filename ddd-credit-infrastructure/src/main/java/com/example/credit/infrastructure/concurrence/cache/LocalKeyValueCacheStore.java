package com.example.credit.infrastructure.concurrence.cache;

import com.example.credit.application.concurrence.CacheStore;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** 本地缓存实现（ConcurrentHashMap + 过期时间戳，懒过期清理）。 */
public class LocalKeyValueCacheStore implements CacheStore {

    private record ExpiringValue(String value, long expireAtMillis) {
    }

    private final ConcurrentHashMap<String, ExpiringValue> store = new ConcurrentHashMap<>();

    @Override
    public Optional<String> get(String key) {
        ExpiringValue v = store.get(key);
        if (v == null) {
            return Optional.empty();
        }
        if (System.currentTimeMillis() >= v.expireAtMillis()) {
            store.remove(key, v);
            return Optional.empty();
        }
        return Optional.of(v.value());
    }

    @Override
    public void put(String key, String value, Duration ttl) {
        store.put(key, new ExpiringValue(value, System.currentTimeMillis() + ttl.toMillis()));
    }

    @Override
    public void evict(String key) {
        store.remove(key);
    }
}
