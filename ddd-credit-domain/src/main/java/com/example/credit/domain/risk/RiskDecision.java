package com.example.credit.domain.risk;

/** 风控决策。 */
public enum RiskDecision {

    APPROVE("通过"),
    REJECT("拒绝");

    private final String description;

    RiskDecision(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
