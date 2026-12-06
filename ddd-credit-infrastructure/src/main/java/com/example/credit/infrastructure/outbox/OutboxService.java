package com.example.credit.infrastructure.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Outbox 写入服务：与业务操作【同一本地事务】调用 append，
 * 保证"业务变更成功 ⇔ 消息记录成功"的原子性。
 */
@Service
@RequiredArgsConstructor
public class OutboxService implements com.example.credit.application.integration.OutboxPort {

    private final OutboxJpaRepository repository;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void append(String topic, Object payload) {
        try {
            OutboxMessage message = new OutboxMessage();
            message.setTopic(topic);
            message.setPayload(objectMapper.writeValueAsString(payload));
            message.setStatus(OutboxMessage.Status.NEW);
            message.setCreatedAt(Instant.now());
            message.setNextRetryAt(Instant.now());
            message.setRetryCount(0);
            repository.save(message);
        } catch (Exception e) {
            throw new IllegalStateException("Outbox 消息序列化失败", e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.List<com.example.credit.application.integration.OutboxEntryDTO> recent(int limit) {
        return repository.findTop50ByOrderByCreatedAtDesc().stream()
                .limit(limit)
                .map(m -> new com.example.credit.application.integration.OutboxEntryDTO(m.getId(), m.getTopic(),
                        m.getStatus().name(), m.getRetryCount(), m.getCreatedAt(), m.getPayload()))
                .toList();
    }
}
