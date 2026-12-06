package com.example.credit.infrastructure.concurrence.cache;

import com.example.credit.application.concurrence.CacheStore;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.util.Optional;

/** Redis 缓存实现（concurrence.cache.type=redis 时启用）。 */
public class RedisKeyValueCacheStore implements CacheStore {

    private final StringRedisTemplate redisTemplate;

    public RedisKeyValueCacheStore(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public Optional<String> get(String key) {
        return Optional.ofNullable(redisTemplate.opsForValue().get("cache:" + key));
    }

    @Override
    public void put(String key, String value, Duration ttl) {
        redisTemplate.opsForValue().set("cache:" + key, value, ttl);
    }

    @Override
    public void evict(String key) {
        redisTemplate.delete("cache:" + key);
    }
}
