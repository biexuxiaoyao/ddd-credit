package com.example.credit.application.collection.dto;

import com.example.credit.domain.collection.CollectionTask;

import java.time.Instant;

/** 催收任务查询结果。 */
public record CollectionTaskDTO(String taskNo, String loanNo, String customerId,
                                int maxOverdueDays, String level, String levelDesc,
                                String status, Instant closedAt) {

    public static CollectionTaskDTO from(CollectionTask task) {
        return new CollectionTaskDTO(task.getId(), task.getLoanNo(), task.getCustomerId(),
                task.getMaxOverdueDays(), task.getLevel().name(), task.getLevel().getDescription(),
                task.getStatus().name(), task.getClosedAt());
    }
}
