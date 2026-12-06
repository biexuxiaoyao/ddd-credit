package com.example.credit.application.integration;

import java.time.Instant;

/** 本地消息表条目查询结果。 */
public record OutboxEntryDTO(Long id, String topic, String status, int retryCount,
                             Instant createdAt, String payload) {
}
