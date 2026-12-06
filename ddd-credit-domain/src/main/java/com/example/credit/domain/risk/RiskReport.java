package com.example.credit.domain.risk;

import java.util.List;

/** 风控评估报告（只读结果对象）。 */
public record RiskReport(String applicationNo, RiskDecision decision,
                         List<String> passedRules, List<String> failedRules) {

    public boolean isApproved() {
        return decision == RiskDecision.APPROVE;
    }
}
