package com.example.credit.application.concurrence;

import com.example.credit.domain.shared.DomainException;

/** 熔断打开——调用被快速拒绝（接口层翻译为 503，可引导降级逻辑）。 */
public class BreakerOpenException extends DomainException {

    public BreakerOpenException(String name) {
        super("下游服务[" + name + "]熔断中，请求被快速失败，请稍后重试或使用降级方案");
    }
}
