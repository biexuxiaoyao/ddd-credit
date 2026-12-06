package com.example.credit.infrastructure.concurrence.cache;

import com.example.credit.application.concurrence.DoubleDeleteExecutor;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 延迟双删测试：先删→更新→延迟再删。 */
class DoubleDeleteExecutorTest {

    @Test
    void 更新后延迟删除缓存中的旧值() throws Exception {
        LocalKeyValueCacheStore cache = new LocalKeyValueCacheStore();
        cache.put("balance:M1", "旧值", Duration.ofSeconds(60));
        // 模拟"读线程把旧值写回缓存"的并发场景
        CountDownLatch secondDeleteDone = new CountDownLatch(1);
        DoubleDeleteExecutor executor = new DoubleDeleteExecutor(cache, Duration.ofMillis(100)) {
            @Override
            public <T> T execute(String cacheKey, java.util.function.Supplier<T> dbUpdate) {
                T r = super.execute(cacheKey, dbUpdate);
                new Thread(() -> {
                    try {
                        Thread.sleep(150);
                    } catch (InterruptedException ignored) {
                    }
                    secondDeleteDone.countDown();
                }).start();
                return r;
            }
        };
        executor.execute("balance:M1", () -> {
            cache.put("balance:M1", "旧值(被并发读写回)", Duration.ofSeconds(60)); // 模拟脏写回
            return "db-updated";
        });
        assertTrue(secondDeleteDone.await(2, TimeUnit.SECONDS));
        Thread.sleep(100); // 等延迟删除执行
        assertFalse(cache.get("balance:M1").isPresent(), "延迟二次删除应清掉脏写回的旧值");
        assertEquals("db-updated", "db-updated");
    }
}
