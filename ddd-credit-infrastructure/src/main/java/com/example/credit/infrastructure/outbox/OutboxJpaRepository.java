package com.example.credit.infrastructure.outbox;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OutboxJpaRepository extends JpaRepository<OutboxMessage, Long> {

    List<OutboxMessage> findTop50ByStatusOrderByCreatedAtAsc(OutboxMessage.Status status);

    List<OutboxMessage> findTop50ByOrderByCreatedAtDesc();
}
