package com.example.credit.application.risk.summary;

import com.example.credit.domain.risk.summary.RiskLevel;

import java.util.List;

/**
 * AI 生成的风险摘要原始结果（应用层契约）。
 *
 * 注意：它还不是领域对象——必须先过合规规约与聚合不变量，
 * 才能转成 {@code RiskSummaryReport}。把"模型产物"与"领域事实"分开，
 * 是为了让"未校验内容绝不落库"这条约束在类型与流程上都成立。
 */
public record GeneratedRiskSummary(String summary, List<String> ruleCodes,
                                   RiskLevel suggestedRiskLevel, double confidence, String model) {

    public GeneratedRiskSummary {
        ruleCodes = ruleCodes == null ? List.of() : List.copyOf(ruleCodes);
    }
}
