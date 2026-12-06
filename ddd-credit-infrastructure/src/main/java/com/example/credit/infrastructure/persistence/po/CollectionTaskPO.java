package com.example.credit.infrastructure.persistence.po;

import com.example.credit.domain.collection.CollectionStatus;
import com.example.credit.domain.collection.OverdueLevel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "t_collection_task")
public class CollectionTaskPO {

    @Id
    @Column(name = "task_no", length = 32)
    private String taskNo;

    @Column(name = "loan_no", length = 32)
    private String loanNo;

    @Column(name = "customer_id", length = 32)
    private String customerId;

    @Column(name = "max_overdue_days")
    private int maxOverdueDays;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private OverdueLevel level;

    @Enumerated(EnumType.STRING)
    @Column(length = 12)
    private CollectionStatus status;

    @Column(name = "closed_at")
    private Instant closedAt;
}
