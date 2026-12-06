package com.example.credit.domain.risk.summary;

/**
 * 风险摘要状态机。
 *
 * AI 生成后只能是 DRAFT：摘要必须由审批人显式"采用"（ATTACHED）或"忽略"
 * （DISMISSED），系统不提供 AI 自动流转的入口。
 */
public enum RiskSummaryStatus {

    DRAFT("待处理"),
    ATTACHED("已采用"),
    DISMISSED("已忽略");

    private final String description;

    RiskSummaryStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
