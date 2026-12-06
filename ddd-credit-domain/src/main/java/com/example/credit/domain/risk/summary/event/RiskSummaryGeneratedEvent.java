package com.example.credit.domain.risk.summary.event;

import com.example.credit.domain.risk.summary.RiskLevel;
import com.example.credit.domain.shared.event.AbstractDomainEvent;
import lombok.Getter;

/** 风险摘要已生成：供审计与模型质量看板订阅（不改变任何审批状态）。 */
@Getter
public class RiskSummaryGeneratedEvent extends AbstractDomainEvent {

    private final String reportId;
    private final String applicationId;
    private final RiskLevel suggestedRiskLevel;
    private final double confidence;
    private final String model;

    public RiskSummaryGeneratedEvent(String reportId, String applicationId, RiskLevel suggestedRiskLevel,
                                     double confidence, String model) {
        this.reportId = reportId;
        this.applicationId = applicationId;
        this.suggestedRiskLevel = suggestedRiskLevel;
        this.confidence = confidence;
        this.model = model;
    }
}
