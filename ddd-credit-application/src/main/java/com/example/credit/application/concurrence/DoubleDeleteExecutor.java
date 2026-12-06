package com.example.credit.application.concurrence;

import java.time.Duration;
import java.util.Collection;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * 延迟双删——【缓存与数据库双写一致性】的过渡方案：
 *   ① 删缓存 → ② 更新 DB → ③ 延迟 N 毫秒再删一次缓存。
 *
 * 为什么删两次？
 * 并发读写下，"读线程"可能在 ①② 之间把【旧值】重新写入缓存；
 * 延迟第二次删除（> 一次读请求+回源耗时）把旧值清掉。
 * 注意：延迟双删仍不能保证强一致，只是把不一致窗口缩到毫秒级；
 * 更彻底的方案：订阅 binlog（Canal）异步删缓存 / 版本号比对（见高并发手册）。
 */
public class DoubleDeleteExecutor {

    private final CacheStore cacheStore;
    private final ScheduledExecutorService scheduler;
    private final Duration delay;

    public DoubleDeleteExecutor(CacheStore cacheStore, Duration delay) {
        this.cacheStore = cacheStore;
        this.delay = delay;
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "cache-double-delete");
            t.setDaemon(true);
            return t;
        });
    }

    /** 模板方法：包裹"更新 DB"动作，自动执行先删+延迟再删。 */
    public <T> T execute(String cacheKey, Supplier<T> dbUpdate) {
        cacheStore.evict(cacheKey);
        try {
            return dbUpdate.get();
        } finally {
            scheduler.schedule(() -> cacheStore.evict(cacheKey), delay.toMillis(), TimeUnit.MILLISECONDS);
        }
    }

    /** 多 key 版本：一次 DB 更新涉及多个缓存 key（如一张凭证涉及多个科目余额）。 */
    public void executeAll(Collection<String> cacheKeys, Runnable dbUpdate) {
        cacheKeys.forEach(cacheStore::evict);
        try {
            dbUpdate.run();
        } finally {
            scheduler.schedule(() -> cacheKeys.forEach(cacheStore::evict),
                    delay.toMillis(), TimeUnit.MILLISECONDS);
        }
    }
}
