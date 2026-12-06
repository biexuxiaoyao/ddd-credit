package com.example.credit.domain.risk.summary;

import com.example.credit.domain.risk.summary.event.RiskSummaryAttachedEvent;
import com.example.credit.domain.risk.summary.event.RiskSummaryGeneratedEvent;
import com.example.credit.domain.shared.AggregateRoot;
import com.example.credit.domain.shared.DomainException;
import lombok.Getter;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

/**
 * 贷前风险摘要聚合根（AI 辅助审批上下文）。
 *
 * 业务定位：审批人打开进件时，AI 把【已命中的风控规则 + 申请信息】
 * 汇总成一段可读的摘要，帮助人更快理解风险点。
 *
 * DDD / 合规要点：
 * 1. AI 是"书记员"而不是"审批人"：本聚合刻意【不提供】approve/reject(申请) 这类方法。
 *    授信审批只能由 {@code CreditApplication} 聚合按状态机完成，AI 摘要永远是 advisory；
 * 2. summary 的长度、规则引用、置信度都是聚合不变量——模型输出再自由，
 *    进入领域后也必须满足这些约束；
 * 3. 状态机 DRAFT→ATTACHED/DISMISSED 只能由人工触发，且只在 DRAFT 状态可流转；
 * 4. 生成事件供审计与模型质量看板订阅，采用事件供下游（审批工作台）记录引用关系。
 */
@Getter
public class RiskSummaryReport extends AggregateRoot<String> {

    /** 低于该置信度的摘要直接拒绝：宁可让审批人自己看材料，也不让弱结论干扰判断。 */
    public static final double MIN_CONFIDENCE = 0.6;

    public static final int MIN_SUMMARY_LENGTH = 30;
    public static final int MAX_SUMMARY_LENGTH = 500;

    private final String id;
    private final String applicationId;
    private final String summary;
    private final List<String> ruleCodes;
    private final RiskLevel suggestedRiskLevel;
    private final double confidence;
    private final String model;
    private final Instant createdAt;
    private RiskSummaryStatus status;
    private String reviewer;
    private String rejectReason;

    private RiskSummaryReport(String id, String applicationId, String summary, List<String> ruleCodes,
                              RiskLevel suggestedRiskLevel, double confidence, String model,
                              RiskSummaryStatus status, String reviewer, String rejectReason,
                              Instant createdAt) {
        this.id = id;
        this.applicationId = applicationId;
        this.summary = summary;
        this.ruleCodes = List.copyOf(ruleCodes);
        this.suggestedRiskLevel = suggestedRiskLevel;
        this.confidence = confidence;
        this.model = model;
        this.status = status;
        this.reviewer = reviewer;
        this.rejectReason = rejectReason;
        this.createdAt = createdAt;
    }

    /** 工厂方法：把一次 AI 生成结果固化为"待处理的摘要"。 */
    public static RiskSummaryReport generate(String applicationId, String summary, List<String> ruleCodes,
                                             RiskLevel suggestedRiskLevel, double confidence, String model) {
        if (applicationId == null || applicationId.isBlank()) {
            throw new DomainException("授信申请编号不能为空");
        }
        String normalizedSummary = summary == null ? null : summary.trim();
        if (normalizedSummary == null || normalizedSummary.isBlank()) {
            throw new DomainException("风险摘要内容不能为空");
        }
        // 用 code point 计数，避免 emoji 等代理对被算成两个字
        int length = normalizedSummary.codePointCount(0, normalizedSummary.length());
        if (length < MIN_SUMMARY_LENGTH || length > MAX_SUMMARY_LENGTH) {
            throw new DomainException("风险摘要长度需在 " + MIN_SUMMARY_LENGTH + "~" + MAX_SUMMARY_LENGTH
                    + " 字之间，实际 " + length);
        }
        if (ruleCodes == null || ruleCodes.isEmpty()) {
            throw new DomainException("风险摘要至少需要引用 1 条规则 code");
        }
        // 去空、去重并保持顺序；白名单校验是聚合的最后一道防线（即使调用方漏掉规约）
        LinkedHashSet<String> normalizedCodes = new LinkedHashSet<>();
        for (String code : ruleCodes) {
            if (code != null && !code.isBlank()) {
                normalizedCodes.add(code.trim().toUpperCase());
            }
        }
        if (normalizedCodes.isEmpty()) {
            throw new DomainException("风险摘要至少需要引用 1 条规则 code");
        }
        for (String code : normalizedCodes) {
            if (!RiskRuleCode.isKnown(code)) {
                throw new DomainException("风险摘要引用了白名单外的规则 code: " + code);
            }
        }
        if (suggestedRiskLevel == null) {
            throw new DomainException("建议风险等级不能为空");
        }
        if (confidence < 0 || confidence > 1) {
            throw new DomainException("置信度必须在 0~1 之间: " + confidence);
        }
        if (model == null || model.isBlank()) {
            throw new DomainException("生成模型标识不能为空");
        }
        RiskSummaryReport report = new RiskSummaryReport("RS-" + UUID.randomUUID().toString().substring(0, 8),
                applicationId, normalizedSummary, List.copyOf(normalizedCodes), suggestedRiskLevel,
                confidence, model.trim(), RiskSummaryStatus.DRAFT, null, null, Instant.now());
        report.registerEvent(new RiskSummaryGeneratedEvent(report.id, applicationId,
                suggestedRiskLevel, confidence, model.trim()));
        return report;
    }

    /** 仅供仓储重建使用。 */
    public static RiskSummaryReport reconstitute(String id, String applicationId, String summary,
                                                 List<String> ruleCodes, RiskLevel suggestedRiskLevel,
                                                 double confidence, String model, RiskSummaryStatus status,
                                                 String reviewer, String rejectReason, Instant createdAt) {
        return new RiskSummaryReport(id, applicationId, summary, ruleCodes, suggestedRiskLevel, confidence,
                model, status, reviewer, rejectReason, createdAt);
    }

    /** 审批人采用该摘要（只表示"参考过"，不代表对申请作出任何审批结论）。 */
    public void attach(String reviewer) {
        requireDraft();
        if (reviewer == null || reviewer.isBlank()) {
            throw new DomainException("操作人不能为空");
        }
        this.status = RiskSummaryStatus.ATTACHED;
        this.reviewer = reviewer.trim();
        registerEvent(new RiskSummaryAttachedEvent(id, applicationId, this.reviewer));
    }

    /** 审批人忽略该摘要，必须说明原因（用于提示词与规则目录迭代）。 */
    public void dismiss(String reviewer, String reason) {
        requireDraft();
        if (reviewer == null || reviewer.isBlank()) {
            throw new DomainException("操作人不能为空");
        }
        if (reason == null || reason.isBlank()) {
            throw new DomainException("忽略原因不能为空");
        }
        this.status = RiskSummaryStatus.DISMISSED;
        this.reviewer = reviewer.trim();
        this.rejectReason = reason.trim();
    }

    private void requireDraft() {
        if (status != RiskSummaryStatus.DRAFT) {
            throw new DomainException("风险摘要当前状态为[" + status.getDescription() + "]，不能重复处理");
        }
    }

    @Override
    public String getId() {
        return id;
    }
}
