package com.example.credit.application.concurrence;

import java.time.Duration;
import java.util.function.Supplier;

/**
 * 分布式锁端口（接口在基础设施层内部，业务经此使用）。
 *
 * 使用约定：
 * 1. 锁粒度要小——锁"period:2026-12"而不是锁"全部结账"；
 * 2. 锁内动作要短——不要在锁内做慢 IO 或等待外部系统；
 * 3. maxWait 是获取锁的最长等待，超时抛 LockAcquireFailedException（快速失败）。
 */
public interface DistributedLock {

    <T> T executeWithLock(String lockKey, Duration maxWait, Supplier<T> action);
}
