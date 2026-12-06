package com.example.credit.infrastructure.outbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * 本地消息表（Outbox 模式）——分布式事务的"最终一致"落地。
 *
 * 原理：业务数据与消息记录在【同一个本地事务】内落库（原子性），
 * 由后台 Relay 异步投递到 MQ/下游，投递失败自动重试，消费方幂等。
 * 一致性保证链条：本地事务原子性 + 投递重试 + 消费幂等 + 定时对账兜底。
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "t_outbox")
public class OutboxMessage {

    public enum Status { NEW, SENT, DEAD }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 64)
    private String topic;

    @Column(length = 4000)
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private Status status;

    private Instant createdAt;

    private Instant nextRetryAt;

    private int retryCount;
}
