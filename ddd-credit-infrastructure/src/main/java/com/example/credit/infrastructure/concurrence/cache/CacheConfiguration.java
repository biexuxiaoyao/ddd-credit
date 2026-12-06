package com.example.credit.infrastructure.concurrence.cache;

import com.example.credit.application.concurrence.DoubleDeleteExecutor;
import com.example.credit.application.concurrence.CacheStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/** 缓存相关装配：默认本地实现，concurrence.cache.type=redis 切换 Redis。 */
@Configuration
public class CacheConfiguration {

    @Bean
    @ConditionalOnProperty(name = "concurrence.cache.type", havingValue = "redis")
    public CacheStore redisCacheStore(org.springframework.data.redis.core.StringRedisTemplate template) {
        return new RedisKeyValueCacheStore(template);
    }

    @Bean
    @ConditionalOnMissingBean(CacheStore.class)
    public CacheStore localCacheStore() {
        return new LocalKeyValueCacheStore();
    }

    @Bean
    public DoubleDeleteExecutor doubleDeleteExecutor(CacheStore cacheStore,
                                                     @Value("${concurrence.double-delete.delay-ms:500}") long delayMs) {
        return new DoubleDeleteExecutor(cacheStore, Duration.ofMillis(delayMs));
    }
}
