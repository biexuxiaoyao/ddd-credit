package com.example.credit.domain.risk.summary;

/**
 * AI 风险摘要建议的风险等级（只是"建议"，不是风控决策）。
 *
 * 为什么要单独建模一个等级，而不是复用 {@code RiskDecision}？
 * RiskDecision 表达的是"通过/拒绝"的最终审批结论，而这里是模型对风险的
 * 主观分级建议；两者的语义与权限边界完全不同，混用会让"AI 不能做审批"
 * 这条约束在类型层面失效。
 */
public enum RiskLevel {

    LOW("低风险"),
    MEDIUM("中风险"),
    HIGH("高风险");

    private final String description;

    RiskLevel(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
