package com.example.credit.infrastructure.acl;

import com.example.credit.application.concurrence.RateLimiter;
import com.example.credit.application.concurrence.RateLimitRejectedException;
import com.example.credit.domain.risk.CreditBureauPort;
import com.example.credit.infrastructure.concurrence.breaker.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 征信机构防腐层适配器（模拟人行征信）：
 * 1.【限流】征信查询按份计费且有 QPS 配额——令牌桶保护配额（超出快速失败）；
 * 2.【熔断】征信接口连续失败自动熔断——风控评估可降级（人工审核）而非无限等待；
 * credit.demo.bureau.fail=true 模拟征信接口故障。
 */
@Slf4j
@Component
public class MockCreditBureauAdapter implements CreditBureauPort {

    private final CircuitBreaker circuitBreaker = new CircuitBreaker("credit-bureau", 2, Duration.ofSeconds(20));
    private final RateLimiter rateLimiter = new com.example.credit.infrastructure.concurrence.ratelimit.TokenBucketRateLimiter(3, 1);
    private final boolean simulateFailure;
    private final AtomicInteger callCount = new AtomicInteger();

    public MockCreditBureauAdapter(@Value("${credit.demo.bureau.fail:false}") boolean simulateFailure) {
        this.simulateFailure = simulateFailure;
    }

    @Override
    public CreditReport query(String idCard) {
        if (!rateLimiter.tryAcquire("bureau:query", 1)) {
            throw new RateLimitRejectedException("bureau:query");
        }
        return circuitBreaker.execute(() -> {
            callCount.incrementAndGet();
            if (simulateFailure) {
                throw new com.example.credit.domain.shared.DomainException("征信接口超时（模拟故障）");
            }
            // 按身份证号确定性生成评分（演示稳定可复现）
            int score = 600 + Math.floorMod(idCard.hashCode(), 250);
            log.info("征信查询成功 idCard={} score={}", idCard, score);
            return new CreditReport(idCard, score, false);
        });
    }
}
