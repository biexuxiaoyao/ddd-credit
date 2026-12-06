package com.example.credit.infrastructure.concurrence.breaker;

import com.example.credit.application.concurrence.BreakerOpenException;
import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/**
 * 熔断器（CLOSED → OPEN → HALF_OPEN 状态机）。
 *
 * 1. CLOSED：正常放行；连续失败数达阈值 → OPEN；
 * 2. OPEN：快速失败（不真正调用下游），冷却期结束后进入 HALF_OPEN；
 * 3. HALF_OPEN：放行有限探测请求（本实现 1 个）；
 *    探测成功 → CLOSED（重置计数）；探测失败 → 重新 OPEN；
 * 4. 时间用注入的 Clock → 测试可拨快时间，无需真实等待冷却期。
 *
 * 生产替代：Resilience4j CircuitBreaker（滑动窗口统计）/ Sentinel。
 */
public class CircuitBreaker {

    public enum State { CLOSED, OPEN, HALF_OPEN }

    private final String name;
    private final int failureThreshold;
    private final Duration openDuration;
    private final Clock clock;

    private final AtomicReference<State> state = new AtomicReference<>(State.CLOSED);
    private final AtomicInteger consecutiveFailures = new AtomicInteger();
    private final AtomicInteger halfOpenProbePermits = new AtomicInteger(1);
    private volatile long openedAtMillis;

    public CircuitBreaker(String name, int failureThreshold, Duration openDuration) {
        this(name, failureThreshold, openDuration, Clock.systemDefaultZone());
    }

    public CircuitBreaker(String name, int failureThreshold, Duration openDuration, Clock clock) {
        this.name = name;
        this.failureThreshold = failureThreshold;
        this.openDuration = openDuration;
        this.clock = clock;
    }

    public <T> T execute(Supplier<T> action) {
        acquire();
        try {
            T result = action.get();
            recordSuccess();
            return result;
        } catch (BreakerOpenException e) {
            throw e;
        } catch (RuntimeException e) {
            recordFailure();
            throw e;
        }
    }

    private void acquire() {
        State cur = state.get();
        if (cur == State.OPEN) {
            if (clock.millis() - openedAtMillis >= openDuration.toMillis()
                    && state.compareAndSet(State.OPEN, State.HALF_OPEN)) {
                halfOpenProbePermits.set(1);
            } else {
                throw new BreakerOpenException(name);
            }
        }
        if (state.get() == State.HALF_OPEN && !halfOpenProbePermits.compareAndSet(1, 0)) {
            throw new BreakerOpenException(name);
        }
    }

    private void recordSuccess() {
        consecutiveFailures.set(0);
        if (state.get() == State.HALF_OPEN) {
            state.set(State.CLOSED);
            halfOpenProbePermits.set(1);
        }
    }

    private void recordFailure() {
        State cur = state.get();
        if (cur == State.HALF_OPEN) {
            trip();
            return;
        }
        if (consecutiveFailures.incrementAndGet() >= failureThreshold) {
            trip();
        }
    }

    private void trip() {
        openedAtMillis = clock.millis();
        state.set(State.OPEN);
        halfOpenProbePermits.set(1);
    }

    public State getState() {
        return state.get();
    }

    public String getName() {
        return name;
    }
}
