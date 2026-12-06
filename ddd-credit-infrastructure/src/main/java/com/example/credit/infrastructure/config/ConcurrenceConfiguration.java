package com.example.credit.infrastructure.config;

import com.example.credit.application.concurrence.RateLimiter;
import com.example.credit.application.concurrence.IdempotentGuard;
import com.example.credit.application.concurrence.IdempotentGuard;
import com.example.credit.infrastructure.concurrence.idempotent.LocalIdempotentStore;
import com.example.credit.application.concurrence.RateLimiter;
import com.example.credit.infrastructure.concurrence.ratelimit.TokenBucketRateLimiter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** 高并发组件装配：幂等守卫、限流器等以 Bean 形式注入业务。 */
@Configuration
public class ConcurrenceConfiguration {

    @Bean
    public IdempotentGuard idempotentGuard() {
        return new LocalIdempotentStore();
    }

    /** 征信与支付通道限流器：桶容量 10，每秒补充 2 个令牌（演示用小值）。 */
    @Bean
    public RateLimiter reportRateLimiter() {
        return new TokenBucketRateLimiter(10, 2);
    }

    @Bean
    public Clock systemClock() {
        return Clock.systemDefaultZone();
    }
}
