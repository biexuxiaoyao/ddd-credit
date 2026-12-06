package com.example.credit.domain.collection.script;

import com.example.credit.domain.collection.script.event.CollectionScriptApprovedEvent;
import com.example.credit.domain.collection.script.event.CollectionScriptGeneratedEvent;
import com.example.credit.domain.shared.AggregateRoot;
import com.example.credit.domain.shared.DomainException;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

/**
 * 催收话术草稿聚合根（贷后强合规上下文）。
 *
 * 为什么话术必须是"草稿 + 人工审批"？
 * 1. 催收话术直接面向债务人，措辞不当会构成骚扰、威胁甚至违法，
 *    AI 生成内容绝不能直接进入外呼系统；
 * 2. 合规校验（{@link CollectionScriptPolicy}）是必要条件，人工审批是充分条件：
 *    规则能拦住显性违规，但语气、语境仍需要人判断；
 * 3. 状态机 DRAFT→APPROVED/REJECTED 只在 DRAFT 可流转，避免"先用了再补审批"。
 *
 * 聚合只负责结构不变量与状态机；合规规则放在领域规约中，两类规则分开演进、分开测试。
 */
@Getter
public class CollectionScriptDraft extends AggregateRoot<String> {

    /** 低于该置信度直接拒绝：宁可让催收员自己写，也不让弱话术进入审批队列。 */
    public static final double MIN_CONFIDENCE = 0.6;

    public static final int MIN_SCRIPT_LENGTH = 20;
    public static final int MAX_SCRIPT_LENGTH = 300;

    private final String id;
    private final String loanId;
    private final CollectionStage stage;
    private final String script;
    private final String model;
    private final Instant createdAt;
    private CollectionScriptStatus status;
    private String reviewer;
    private String rejectReason;

    private CollectionScriptDraft(String id, String loanId, CollectionStage stage, String script, String model,
                                  CollectionScriptStatus status, String reviewer, String rejectReason,
                                  Instant createdAt) {
        this.id = id;
        this.loanId = loanId;
        this.stage = stage;
        this.script = script;
        this.model = model;
        this.status = status;
        this.reviewer = reviewer;
        this.rejectReason = rejectReason;
        this.createdAt = createdAt;
    }

    /** 工厂方法：生成一份待审批话术草稿，并记录"草稿已生成"事件。 */
    public static CollectionScriptDraft generate(String loanId, CollectionStage stage, String script, String model) {
        if (loanId == null || loanId.isBlank()) {
            throw new DomainException("借据号不能为空");
        }
        if (stage == null) {
            throw new DomainException("催收阶段不能为空");
        }
        String normalizedScript = script == null ? null : script.trim();
        if (normalizedScript == null || normalizedScript.isBlank()) {
            throw new DomainException("催收话术不能为空");
        }
        // 用 code point 计数，避免 emoji 等代理对被算成两个字
        int length = normalizedScript.codePointCount(0, normalizedScript.length());
        if (length < MIN_SCRIPT_LENGTH || length > MAX_SCRIPT_LENGTH) {
            throw new DomainException("催收话术长度需在 " + MIN_SCRIPT_LENGTH + "~" + MAX_SCRIPT_LENGTH
                    + " 字之间，实际 " + length);
        }
        if (model == null || model.isBlank()) {
            throw new DomainException("生成模型标识不能为空");
        }
        CollectionScriptDraft draft = new CollectionScriptDraft("CS-" + UUID.randomUUID().toString().substring(0, 8),
                loanId, stage, normalizedScript, model.trim(), CollectionScriptStatus.DRAFT,
                null, null, Instant.now());
        draft.registerEvent(new CollectionScriptGeneratedEvent(draft.id, loanId, stage, draft.model));
        return draft;
    }

    /** 仅供仓储重建使用。 */
    public static CollectionScriptDraft reconstitute(String id, String loanId, CollectionStage stage,
                                                     String script, String model, CollectionScriptStatus status,
                                                     String reviewer, String rejectReason, Instant createdAt) {
        return new CollectionScriptDraft(id, loanId, stage, script, model, status, reviewer,
                rejectReason, createdAt);
    }

    /** 人工审批通过：只有待审批状态可以流转，通过后话术才允许实际使用。 */
    public void approve(String reviewer) {
        requireDraft();
        if (reviewer == null || reviewer.isBlank()) {
            throw new DomainException("审批人不能为空");
        }
        this.status = CollectionScriptStatus.APPROVED;
        this.reviewer = reviewer.trim();
        registerEvent(new CollectionScriptApprovedEvent(id, loanId, stage, this.reviewer));
    }

    /** 人工驳回：必须记录原因，用于迭代提示词与合规规则。 */
    public void reject(String reviewer, String reason) {
        requireDraft();
        if (reviewer == null || reviewer.isBlank()) {
            throw new DomainException("审批人不能为空");
        }
        if (reason == null || reason.isBlank()) {
            throw new DomainException("驳回原因不能为空");
        }
        this.status = CollectionScriptStatus.REJECTED;
        this.reviewer = reviewer.trim();
        this.rejectReason = reason.trim();
    }

    private void requireDraft() {
        if (status != CollectionScriptStatus.DRAFT) {
            throw new DomainException("催收话术当前状态为[" + status.getDescription() + "]，不能重复审批");
        }
    }

    @Override
    public String getId() {
        return id;
    }
}
