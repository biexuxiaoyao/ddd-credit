package com.example.credit.infrastructure.concurrence.cache;

import com.example.credit.application.concurrence.SingleflightLoader;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Singleflight 测试：并发同 key 只回源一次。 */
class SingleflightLoaderTest {

    @Test
    void 并发加载同一key只回源一次() throws Exception {
        SingleflightLoader<String, String> loader = new SingleflightLoader<>();
        AtomicInteger dbHits = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(10);
        for (int i = 0; i < 10; i++) {
            pool.submit(() -> loader.load("hot-key", () -> {
                dbHits.incrementAndGet();
                try {
                    Thread.sleep(50); // 模拟慢 DB
                } catch (InterruptedException ignored) {
                }
                return "value";
            }));
        }
        pool.shutdown();
        pool.awaitTermination(5, TimeUnit.SECONDS);
        assertEquals(1, dbHits.get());
        assertEquals(1, loader.getLoadCount());
    }

    @Test
    void 不同key各自回源() {
        SingleflightLoader<String, String> loader = new SingleflightLoader<>();
        loader.load("a", () -> "va");
        loader.load("b", () -> "vb");
        assertEquals(2, loader.getLoadCount());
    }

    @Test
    void 加载失败向等待者传播异常() throws Exception {
        SingleflightLoader<String, String> loader = new SingleflightLoader<>();
        ExecutorService pool = Executors.newFixedThreadPool(5);
        AtomicInteger failures = new AtomicInteger();
        for (int i = 0; i < 5; i++) {
            pool.submit(() -> {
                try {
                    loader.load("bad-key", () -> {
                        throw new IllegalStateException("db down");
                    });
                } catch (Exception e) {
                    failures.incrementAndGet();
                }
            });
        }
        pool.shutdown();
        pool.awaitTermination(5, TimeUnit.SECONDS);
        assertEquals(5, failures.get());
    }
}
