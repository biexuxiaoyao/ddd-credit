package com.example.credit.infrastructure.concurrence.idempotent;

import com.example.credit.application.concurrence.IdempotentGuard;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 幂等守卫测试。 */
class IdempotentGuardTest {

    @Test
    void 首次请求获得执行权_重复请求被拦截() {
        IdempotentGuard guard = new LocalIdempotentStore();
        assertTrue(guard.tryBegin("txn-1"));
        assertFalse(guard.tryBegin("txn-1"));
        guard.complete("txn-1");
        assertFalse(guard.tryBegin("txn-1"));
    }

    @Test
    void 失败后释放允许重试() {
        IdempotentGuard guard = new LocalIdempotentStore();
        assertTrue(guard.tryBegin("txn-2"));
        guard.fail("txn-2");
        assertTrue(guard.tryBegin("txn-2"));
    }
}
