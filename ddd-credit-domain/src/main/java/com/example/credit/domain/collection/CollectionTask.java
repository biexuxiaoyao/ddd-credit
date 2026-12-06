package com.example.credit.domain.collection;

import com.example.credit.domain.shared.AggregateRoot;

import java.time.Instant;
import java.util.Objects;

/** 催收任务聚合根（贷后，轻量建模：状态少、规则薄，聚合足够）。 */
public class CollectionTask extends AggregateRoot<String> {

    private final String taskNo;
    private final String loanNo;
    private final String customerId;
    private int maxOverdueDays;
    private OverdueLevel level;
    private CollectionStatus status;
    private Instant closedAt;

    CollectionTask(String taskNo, String loanNo, String customerId, int maxOverdueDays, OverdueLevel level) {
        Objects.requireNonNull(taskNo, "任务号不能为空");
        this.taskNo = taskNo;
        this.loanNo = loanNo;
        this.customerId = customerId;
        this.maxOverdueDays = maxOverdueDays;
        this.level = level;
        this.status = CollectionStatus.OPEN;
    }

    /** 仅供基础设施层重建聚合使用。 */
    public static CollectionTask reconstitute(String taskNo, String loanNo, String customerId,
                                              int maxOverdueDays, OverdueLevel level,
                                              CollectionStatus status, Instant closedAt) {
        CollectionTask task = new CollectionTask(taskNo, loanNo, customerId, maxOverdueDays, level);
        task.status = status;
        task.closedAt = closedAt;
        return task;
    }

    /** 逾期加深 → 升级分类等级。 */
    public void escalate(int latestOverdueDays) {
        if (status != CollectionStatus.OPEN) {
            return;
        }
        if (latestOverdueDays > maxOverdueDays) {
            this.maxOverdueDays = latestOverdueDays;
            this.level = OverdueLevel.classify(latestOverdueDays);
        }
    }

    public void close() {
        this.status = CollectionStatus.CLOSED;
        this.closedAt = Instant.now();
    }

    @Override
    public String getId() {
        return taskNo;
    }

    public String getLoanNo() { return loanNo; }
    public String getCustomerId() { return customerId; }
    public int getMaxOverdueDays() { return maxOverdueDays; }
    public OverdueLevel getLevel() { return level; }
    public CollectionStatus getStatus() { return status; }
    public Instant getClosedAt() { return closedAt; }
}
