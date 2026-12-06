package com.example.credit.domain.risk.summary.event;

import com.example.credit.domain.shared.event.AbstractDomainEvent;
import lombok.Getter;

/** 审批人已采用风险摘要：仅记录"参考关系"，不代表审批通过。 */
@Getter
public class RiskSummaryAttachedEvent extends AbstractDomainEvent {

    private final String reportId;
    private final String applicationId;
    private final String reviewer;

    public RiskSummaryAttachedEvent(String reportId, String applicationId, String reviewer) {
        this.reportId = reportId;
        this.applicationId = applicationId;
        this.reviewer = reviewer;
    }
}
