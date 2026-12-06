package com.example.credit.infrastructure.acl;

import com.example.credit.application.concurrence.RateLimiter;
import com.example.credit.domain.repayment.PaymentChannelGateway;
import com.example.credit.infrastructure.concurrence.breaker.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

/** 支付渠道防腐层（放款/代扣模拟）：限流 + 熔断保护资金通道。 */
@Slf4j
@Component
public class MockPaymentGateway implements PaymentChannelGateway {

    private final CircuitBreaker circuitBreaker = new CircuitBreaker("payment-channel", 3, Duration.ofSeconds(30));
    private final RateLimiter rateLimiter = new com.example.credit.infrastructure.concurrence.ratelimit.TokenBucketRateLimiter(10, 2);
    private final boolean simulateFailure;

    public MockPaymentGateway(@Value("${credit.demo.pay.fail:false}") boolean simulateFailure) {
        this.simulateFailure = simulateFailure;
    }

    private GatewayResult call(String bizNo, java.math.BigDecimal amount, String scene) {
        if (!rateLimiter.tryAcquire("payment:" + scene, 1)) {
            throw new com.example.credit.application.concurrence.RateLimitRejectedException("payment:" + scene);
        }
        return circuitBreaker.execute(() -> {
            if (simulateFailure) {
                throw new com.example.credit.domain.shared.DomainException("支付渠道超时（模拟故障）");
            }
            String txnNo = "PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            log.info("支付渠道{}成功 bizNo={} amount={} txnNo={}", scene, bizNo, amount, txnNo);
            return new GatewayResult(true, txnNo, "成功");
        });
    }

    @Override
    public GatewayResult disburse(String loanNo, com.example.credit.domain.shared.model.Money amount, String channel) {
        return call(loanNo, amount.amount(), "disburse");
    }

    @Override
    public GatewayResult collect(String repayNo, com.example.credit.domain.shared.model.Money amount, String channel) {
        return call(repayNo, amount.amount(), "collect");
    }
}
