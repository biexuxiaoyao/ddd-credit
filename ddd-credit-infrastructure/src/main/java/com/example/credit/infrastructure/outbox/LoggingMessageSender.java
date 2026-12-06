package com.example.credit.infrastructure.outbox;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** 默认投递器：打印日志模拟发送成功（沙箱无 MQ 也可跑通流程）。 */
@Slf4j
@Component
@ConditionalOnProperty(name = "messaging.type", havingValue = "local", matchIfMissing = true)
public class LoggingMessageSender implements MessageSender {

    @Override
    public void send(String topic, String payload) {
        log.info("[OUTBOX-SENT] topic={} payload={}", topic, payload);
    }
}
