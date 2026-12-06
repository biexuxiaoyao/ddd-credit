package com.example.credit.application.concurrence;

/**
 * 幂等守卫端口：防重复提交/防重复回调。
 *
 * 生产三种落地方式（详见高并发手册）：
 * 1. DB 唯一索引：t_idempotent(key UNIQUE) insert-or-ignore——最可靠，天然防并发；
 * 2. Redis SETNX + TTL：高性能，需处理 TTL 内失败重试；
 * 3. 业务状态机：如支付单从 PROCESSING→SUCCESS 只允许一次。
 * 本项目外部交易号回调用方式 1+3 双保险，此处接口供本地演示。
 */
public interface IdempotentGuard {

    /** 尝试开始处理：true=首次；false=重复请求。 */
    boolean tryBegin(String key);

    /** 处理成功：保留记录，窗口期内重复请求被拦截。 */
    void complete(String key);

    /** 处理失败：释放记录，允许下次重试。 */
    void fail(String key);
}
