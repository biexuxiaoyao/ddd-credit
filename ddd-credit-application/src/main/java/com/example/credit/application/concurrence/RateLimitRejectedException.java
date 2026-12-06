package com.example.credit.application.concurrence;

import com.example.credit.domain.shared.DomainException;

/** 触发限流（接口层翻译为 429 Too Many Requests）。 */
public class RateLimitRejectedException extends DomainException {

    public RateLimitRejectedException(String key) {
        super("请求过于频繁，触发限流: " + key + "，请稍后重试");
    }
}
