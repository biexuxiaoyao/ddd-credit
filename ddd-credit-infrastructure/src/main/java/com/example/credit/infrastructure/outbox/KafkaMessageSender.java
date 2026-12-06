package com.example.credit.infrastructure.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/** Kafka 投递器（messaging.type=kafka 时启用）。 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "messaging.type", havingValue = "kafka")
public class KafkaMessageSender implements MessageSender {

    private final KafkaTemplate<String, String> kafkaTemplate;

    @Override
    public void send(String topic, String payload) {
        kafkaTemplate.send(topic, topic, payload);
        log.info("[OUTBOX-KAFKA] topic={} 已投递", topic);
    }
}
