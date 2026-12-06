package com.example.credit.application.concurrence;

import java.time.Duration;
import java.util.Optional;

/** 缓存存储端口：默认本地实现，配置切换 Redis 实现（接口不变）。 */
public interface CacheStore {

    Optional<String> get(String key);

    void put(String key, String value, Duration ttl);

    void evict(String key);
}
