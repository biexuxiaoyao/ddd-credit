package com.example.credit.infrastructure.concurrence.lock;

import com.example.credit.application.concurrence.DistributedLock;
import com.example.credit.application.concurrence.LockAcquireFailedException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Redis 分布式锁（SET NX PX + Lua 校验释放）。
 *
 * 关键知识点：
 * 1. 加锁必须原子：SET key value NX PX ttl（不能先 SET 再 EXPIRE 两步，宕机会死锁）；
 * 2. value 存唯一标识（UUID）：释放时用 Lua 校验"是自己的锁才能删"，
 *    防止误删别人的锁（A 超时释放了 B 刚拿到的锁）；
 * 3. 看门狗（watchdog）：业务时长不确定时，Redisson 会在后台自动续期；
 *    本实现通过 leaseTime 预留足量时间，教学演示足够；
 * 4. Redis 主从切换丢锁问题 → RedLock 争议 → 生产更稳妥的做法：
 *    锁只做"优化并发"，最终一致靠 DB 唯一约束/乐观锁兜底（见信贷项目 CreditLinePO @Version）。
 */
public class RedisDistributedLock implements DistributedLock {

    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then "
                    + "return redis.call('del', KEYS[1]) else return 0 end", Long.class);

    private final StringRedisTemplate redisTemplate;

    public RedisDistributedLock(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public <T> T executeWithLock(String lockKey, Duration maxWait, Supplier<T> action) {
        String lockValue = UUID.randomUUID().toString();
        String key = "lock:" + lockKey;
        long deadline = System.currentTimeMillis() + maxWait.toMillis();
        boolean acquired = false;
        try {
            while (System.currentTimeMillis() < deadline) {
                Boolean ok = redisTemplate.opsForValue()
                        .setIfAbsent(key, lockValue, Duration.ofSeconds(30));
                if (Boolean.TRUE.equals(ok)) {
                    acquired = true;
                    break;
                }
                try {
                    Thread.sleep(20);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            if (!acquired) {
                throw new LockAcquireFailedException(lockKey);
            }
            return action.get();
        } finally {
            if (acquired) {
                redisTemplate.execute(UNLOCK_SCRIPT, List.of(key), lockValue);
            }
        }
    }
}
