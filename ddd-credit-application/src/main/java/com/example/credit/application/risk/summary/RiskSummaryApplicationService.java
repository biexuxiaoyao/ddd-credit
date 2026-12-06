package com.example.credit.application.risk.summary;

import com.example.credit.application.ai.AiOutputInvalidException;
import com.example.credit.application.risk.summary.RiskSummaryGenerationRequest.RiskRuleRef;
import com.example.credit.domain.application.CreditApplication;
import com.example.credit.domain.application.CreditApplicationRepository;
import com.example.credit.domain.risk.summary.RiskRuleCode;
import com.example.credit.domain.risk.summary.RiskSummaryPolicy;
import com.example.credit.domain.risk.summary.RiskSummaryReport;
import com.example.credit.domain.risk.summary.RiskSummaryReportRepository;
import com.example.credit.domain.shared.ResourceNotFoundException;
import com.example.credit.domain.shared.event.DomainEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

/**
 * 风险摘要用例编排。
 *
 * 顺序即安全边界：
 *   加载进件 → 组装最小上下文 → 调 AI 端口 → 置信度门槛
 *   → 领域合规规约 → 聚合不变量 → 落库 → 发事件
 *
 * 任何一步失败都不会产生"半成品摘要"；模型输出在被领域校验之前，
 * 绝不会进入仓储，更不会进入审批工作台。
 */
@Service
@RequiredArgsConstructor
public class RiskSummaryApplicationService {

    private final CreditApplicationRepository creditApplicationRepository;
    private final RiskSummaryReportRepository riskSummaryReportRepository;
    private final RiskSummaryGenerator riskSummaryGenerator;
    private final RiskSummaryPolicy riskSummaryPolicy;
    private final DomainEventPublisher domainEventPublisher;

    /** 用例：为进件生成一份待处理的风险摘要（advisory，不改变申请状态）。 */
    @Transactional
    public String generate(String applicationId) {
        CreditApplication application = creditApplicationRepository.find(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("授信申请不存在: " + applicationId));

        GeneratedRiskSummary generated = riskSummaryGenerator.generate(buildRequest(application));
        if (generated.confidence() < RiskSummaryReport.MIN_CONFIDENCE) {
            throw new AiOutputInvalidException(
                    "AI 风险摘要置信度不足（" + generated.confidence() + "），请人工阅读原始材料");
        }
        // 先合规、后聚合：违规内容直接拒绝，绝不落库
        riskSummaryPolicy.assertCompliant(generated.summary(), generated.ruleCodes());

        RiskSummaryReport report = RiskSummaryReport.generate(applicationId, generated.summary(),
                generated.ruleCodes(), generated.suggestedRiskLevel(), generated.confidence(),
                generated.model());
        riskSummaryReportRepository.save(report);
        domainEventPublisher.publishAll(report.pullDomainEvents());
        return report.getId();
    }

    /** 用例：审批人采用摘要（仅标记"参考过"，不产生任何审批结论）。 */
    @Transactional
    public void attach(String reportId, String reviewer) {
        RiskSummaryReport report = load(reportId);
        report.attach(reviewer);
        riskSummaryReportRepository.save(report);
        domainEventPublisher.publishAll(report.pullDomainEvents());
    }

    /** 用例：审批人忽略摘要，并记录原因用于提示词/规则目录迭代。 */
    @Transactional
    public void dismiss(String reportId, String reviewer, String reason) {
        RiskSummaryReport report = load(reportId);
        report.dismiss(reviewer, reason);
        riskSummaryReportRepository.save(report);
        domainEventPublisher.publishAll(report.pullDomainEvents());
    }

    /** 查询单份摘要（审批工作台使用）。 */
    public RiskSummaryReport get(String reportId) {
        return load(reportId);
    }

    /**
     * 组装最小上下文：只给 AI 申请要素与规则目录，不给 PII。
     *
     * 规则目录来自领域白名单 {@link RiskRuleCode}，与现有规则链一一对应；
     * 模型只能从中引用，引用目录外 code 会被规约拒绝。
     */
    private RiskSummaryGenerationRequest buildRequest(CreditApplication application) {
        List<RiskRuleRef> catalog = Arrays.stream(RiskRuleCode.values())
                .map(code -> new RiskRuleRef(code.getCode(), code.getRuleName()))
                .toList();
        return new RiskSummaryGenerationRequest(
                application.getId(),
                application.getApplyAmount().amount().toPlainString(),
                application.getTermMonths(),
                application.getMonthlyIncome() == null
                        ? "未提供" : application.getMonthlyIncome().amount().toPlainString(),
                application.getPurpose(),
                catalog);
    }

    private RiskSummaryReport load(String reportId) {
        return riskSummaryReportRepository.find(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("风险摘要不存在: " + reportId));
    }
}
