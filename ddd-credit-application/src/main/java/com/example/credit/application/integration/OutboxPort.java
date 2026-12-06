package com.example.credit.application.integration;

import java.util.List;

/**
 * 本地消息表端口（应用层声明，基础设施实现）。
 * append 与业务同事务调用（原子性）；recent 供运维观测 NEW/SENT/DEAD 状态。
 */
public interface OutboxPort {

    void append(String topic, Object payload);

    List<OutboxEntryDTO> recent(int limit);
}
