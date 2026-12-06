package com.example.credit.infrastructure.messaging;

import com.example.credit.domain.shared.event.DomainEvent;
import com.example.credit.domain.shared.event.DomainEventPublisher;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Kafka 领域事件发布器（messaging.type=kafka 时启用）。
 * 进程内事件 → Kafka 事件的切换示例：领域层接口不变，实现替换。
 * 领域事件（不可变事实）适合 Kafka；需要事务/延迟语义的业务消息走 RocketMQ（对比见文档）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "messaging.type", havingValue = "kafka")
public class KafkaDomainEventPublisher implements DomainEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public void publish(DomainEvent event) {
        try {
            String json = objectMapper.writeValueAsString(event);
            kafkaTemplate.send("erp-domain-events", event.getEventId().toString(), json);
        } catch (Exception e) {
            log.error("Kafka 领域事件发布失败 eventId={}", event.getEventId(), e);
        }
    }
}
