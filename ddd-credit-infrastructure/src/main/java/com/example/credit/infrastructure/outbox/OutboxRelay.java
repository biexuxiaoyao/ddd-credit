package com.example.credit.infrastructure.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Outbox 投递器：定时扫描 NEW 消息 → 投递 → 标记 SENT；失败按指数退避重试。
 *
 * 知识点：
 * 1. 至少一次投递（at-least-once）→ 消费方必须幂等；
 * 2. 重试耗尽进入 DEAD，由人工/对账任务介入（最终一致的安全网）；
 * 3. 生产环境多实例部署时，Relay 需要分片/抢占（如 Shlocking: SELECT ... FOR UPDATE SKIP LOCKED）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxRelay {

    private final OutboxJpaRepository repository;
    private final MessageSender messageSender;

    @Scheduled(fixedDelayString = "${concurrence.outbox.relay-interval-ms:2000}")
    @Transactional
    public void relay() {
        for (OutboxMessage message : repository.findTop50ByStatusOrderByCreatedAtAsc(OutboxMessage.Status.NEW)) {
            if (message.getNextRetryAt().isAfter(Instant.now())) {
                continue;
            }
            try {
                messageSender.send(message.getTopic(), message.getPayload());
                message.setStatus(OutboxMessage.Status.SENT);
            } catch (Exception e) {
                int retry = message.getRetryCount() + 1;
                message.setRetryCount(retry);
                long backoffMillis = Math.min(60_000L, 500L * (1L << Math.min(retry, 7)));
                message.setNextRetryAt(Instant.now().plusMillis(backoffMillis));
                if (retry >= 10) {
                    message.setStatus(OutboxMessage.Status.DEAD);
                    log.error("[OUTBOX-DEAD] topic={} id={}", message.getTopic(), message.getId());
                } else {
                    log.warn("[OUTBOX-RETRY] topic={} retry={}", message.getTopic(), retry);
                }
            }
        }
    }
}
