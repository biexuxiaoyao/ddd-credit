package com.example.credit.infrastructure.concurrence.lock;

import com.example.credit.application.concurrence.DistributedLock;
import com.example.credit.application.concurrence.LockAcquireFailedException;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * 本地"分布式锁"实现（单机演示用）：按 key 建立条纹锁（lock striping）。
 *
 * JUC 知识点：
 * 1. 锁条纹——不为每个 key new 一把锁（内存爆炸），按 key 映射到固定 ReentrantLock；
 * 2. tryLock(maxWait) 带超时获取，避免死等；
 * 3. 单机锁在多实例部署下【无效】，生产必须换 Redis 锁（接口不变，实现替换）。
 */
public class LocalDistributedLock implements DistributedLock {

    private final ConcurrentHashMap<String, ReentrantLock> locks = new ConcurrentHashMap<>();

    @Override
    public <T> T executeWithLock(String lockKey, Duration maxWait, Supplier<T> action) {
        ReentrantLock lock = locks.computeIfAbsent(lockKey, k -> new ReentrantLock());
        boolean acquired = false;
        try {
            acquired = lock.tryLock(maxWait.toMillis(), java.util.concurrent.TimeUnit.MILLISECONDS);
            if (!acquired) {
                throw new LockAcquireFailedException(lockKey);
            }
            return action.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LockAcquireFailedException(lockKey);
        } finally {
            if (acquired) {
                lock.unlock();
            }
        }
    }
}
