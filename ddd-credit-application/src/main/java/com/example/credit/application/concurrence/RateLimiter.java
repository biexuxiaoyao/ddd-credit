package com.example.credit.application.concurrence;

/** 限流器接口：按 key 限流（如按接口、按客户）。 */
public interface RateLimiter {

    /** 尝试获取 permits 个许可；false = 被限流。 */
    boolean tryAcquire(String key, int permits);
}
