package com.example.credit.infrastructure.concurrence.lock;

import com.example.credit.application.concurrence.DistributedLock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 分布式锁装配：默认本地锁（沙箱可运行）；
 * 配置 concurrence.lock.type=redis 时切换为 Redis 实现——接口不变，一行配置切换。
 */
@Configuration
public class LockConfiguration {

    @Bean
    @ConditionalOnProperty(name = "concurrence.lock.type", havingValue = "redis")
    public DistributedLock redisDistributedLock(org.springframework.data.redis.core.StringRedisTemplate template) {
        return new RedisDistributedLock(template);
    }

    @Bean
    @ConditionalOnMissingBean(DistributedLock.class)
    public DistributedLock localDistributedLock() {
        return new LocalDistributedLock();
    }
}
