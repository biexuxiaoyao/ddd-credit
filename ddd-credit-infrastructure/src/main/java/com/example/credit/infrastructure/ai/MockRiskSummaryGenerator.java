package com.example.credit.infrastructure.ai;

import com.example.credit.application.risk.summary.GeneratedRiskSummary;
import com.example.credit.application.risk.summary.RiskSummaryGenerationRequest;
import com.example.credit.application.risk.summary.RiskSummaryGenerator;
import com.example.credit.domain.risk.summary.RiskLevel;
import com.example.credit.domain.risk.summary.RiskRuleCode;

import java.util.Arrays;
import java.util.List;

/**
 * 确定性风险摘要生成器：默认启用，无需 API Key、无网络、可重复。
 *
 * 它的存在不是为了"假装有 AI"，而是让整个应用（含演示与测试）在没有外部依赖时
 * 也能跑通完整业务闭环；真实模型通过 app.ai.provider=spring-ai 切换。
 *
 * 注意：摘要只陈述申请要素与规则口径，明确声明"不构成审批意见"——
 * AI 没有审批权限，这句话也由领域规约（禁止决策词）兜底。
 */
public class MockRiskSummaryGenerator implements RiskSummaryGenerator {

    @Override
    public GeneratedRiskSummary generate(RiskSummaryGenerationRequest request) {
        // 只引用请求给定的规则目录；目录为空时退回领域白名单，仍不会编造 code
        List<String> codes = request.ruleCatalog().isEmpty()
                ? Arrays.stream(RiskRuleCode.values()).map(RiskRuleCode::getCode).toList()
                : request.ruleCatalog().stream().map(RiskSummaryGenerationRequest.RiskRuleRef::code).toList();

        String amount = request.applyAmount() == null ? "未提供" : request.applyAmount();
        String income = request.monthlyIncome() == null ? "未提供" : request.monthlyIncome();
        String purpose = request.purpose() == null || request.purpose().isBlank()
                ? "未说明" : request.purpose();
        String codeText = String.join("、", codes);

        String summary = "进件 " + request.applicationId() + " 申请金额 " + amount
                + " 元、期限 " + request.termMonths() + " 个月，申报月收入 " + income
                + " 元，资金用途为" + purpose + "。本次可引用规则：" + codeText
                + "。请审批人结合征信明细、还款能力与人工调查综合判断；"
                + "本摘要仅汇总申请信息与规则口径，不构成审批意见。";

        return new GeneratedRiskSummary(summary, codes, RiskLevel.MEDIUM, 0.88, "mock-deterministic");
    }
}
