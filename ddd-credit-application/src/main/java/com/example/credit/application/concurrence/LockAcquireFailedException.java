package com.example.credit.application.concurrence;

import com.example.credit.domain.shared.DomainException;

/** 获取分布式锁超时/失败（快速失败，由接口层翻译为 409/429）。 */
public class LockAcquireFailedException extends DomainException {

    public LockAcquireFailedException(String lockKey) {
        super("操作繁忙，获取锁失败: " + lockKey + "，请稍后重试");
    }
}
