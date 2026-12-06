package com.example.credit.application.risk.summary;

/**
 * 风险摘要生成端口（Port）。
 *
 * 为什么端口在应用层？
 * "生成一段摘要"本身没有业务不变量；真正的不变量（PII、决策词、规则白名单、
 * 状态机）在领域层。把外部 AI 能力挡在应用层，领域模型可以对 AI 一无所知。
 */
public interface RiskSummaryGenerator {

    GeneratedRiskSummary generate(RiskSummaryGenerationRequest request);
}
