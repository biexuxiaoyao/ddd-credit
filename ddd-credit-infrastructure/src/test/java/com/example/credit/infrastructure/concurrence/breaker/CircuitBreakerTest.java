package com.example.credit.infrastructure.concurrence.breaker;

import com.example.credit.application.concurrence.BreakerOpenException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 熔断器测试：CLOSED→OPEN→HALF_OPEN→CLOSED 全状态机。 */
class CircuitBreakerTest {

    @Test
    void 连续失败达到阈值触发熔断() {
        CircuitBreaker breaker = new CircuitBreaker("test", 3, Duration.ofSeconds(30));
        for (int i = 0; i < 3; i++) {
            assertThrows(RuntimeException.class, () -> breaker.execute(() -> {
                throw new IllegalStateException("fail");
            }));
        }
        assertEquals(CircuitBreaker.State.OPEN, breaker.getState());
        assertThrows(BreakerOpenException.class, () -> breaker.execute(() -> "ok"));
    }

    @Test
    void 冷却后半开探测成功则恢复闭合() {
        AtomicLong millis = new AtomicLong(0);
        Clock clock = Clock.fixed(Instant.ofEpochMilli(0), ZoneId.systemDefault());
        // 用可变时钟：包装 AtomicLong
        Clock mutableClock = new Clock() {
            @Override public ZoneId getZone() { return ZoneId.systemDefault(); }
            @Override public Clock withZone(ZoneId zone) { return this; }
            @Override public Instant instant() { return Instant.ofEpochMilli(millis.get()); }
        };
        CircuitBreaker breaker = new CircuitBreaker("test", 2, Duration.ofSeconds(30), mutableClock);
        for (int i = 0; i < 2; i++) {
            assertThrows(RuntimeException.class, () -> breaker.execute(() -> { throw new IllegalStateException(); }));
        }
        assertEquals(CircuitBreaker.State.OPEN, breaker.getState());
        millis.addAndGet(31_000); // 拨快越过冷却期
        assertEquals("ok", breaker.execute(() -> "ok")); // HALF_OPEN 探测成功
        assertEquals(CircuitBreaker.State.CLOSED, breaker.getState());
    }

    @Test
    void 冷却期内仍然快速失败() {
        AtomicLong millis = new AtomicLong(0);
        Clock mutableClock = new Clock() {
            @Override public ZoneId getZone() { return ZoneId.systemDefault(); }
            @Override public Clock withZone(ZoneId zone) { return this; }
            @Override public Instant instant() { return Instant.ofEpochMilli(millis.get()); }
        };
        CircuitBreaker breaker = new CircuitBreaker("test", 1, Duration.ofSeconds(30), mutableClock);
        assertThrows(RuntimeException.class, () -> breaker.execute(() -> { throw new IllegalStateException(); }));
        millis.addAndGet(10_000); // 未到冷却期
        assertThrows(BreakerOpenException.class, () -> breaker.execute(() -> "ok"));
    }

    @Test
    void 半开状态探测失败重新熔断() {
        AtomicLong millis = new AtomicLong(0);
        Clock mutableClock = new Clock() {
            @Override public ZoneId getZone() { return ZoneId.systemDefault(); }
            @Override public Clock withZone(ZoneId zone) { return this; }
            @Override public Instant instant() { return Instant.ofEpochMilli(millis.get()); }
        };
        CircuitBreaker breaker = new CircuitBreaker("test", 1, Duration.ofSeconds(30), mutableClock);
        assertThrows(RuntimeException.class, () -> breaker.execute(() -> { throw new IllegalStateException(); }));
        millis.addAndGet(31_000);
        assertThrows(RuntimeException.class, () -> breaker.execute(() -> { throw new IllegalStateException(); }));
        assertEquals(CircuitBreaker.State.OPEN, breaker.getState());
        assertTrue(true);
    }
}
