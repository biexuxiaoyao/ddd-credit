package com.example.credit.application.collection.script;

import com.example.credit.application.ai.AiOutputInvalidException;
import com.example.credit.domain.collection.script.CollectionScriptDraft;
import com.example.credit.domain.collection.script.CollectionScriptDraftRepository;
import com.example.credit.domain.collection.script.CollectionScriptPolicy;
import com.example.credit.domain.collection.script.CollectionStage;
import com.example.credit.domain.loan.Loan;
import com.example.credit.domain.loan.LoanRepository;
import com.example.credit.domain.shared.DomainException;
import com.example.credit.domain.shared.ResourceNotFoundException;
import com.example.credit.domain.shared.event.DomainEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * 催收话术用例编排（强合规路径）。
 *
 * 顺序即安全边界：
 *   加载借据 → 组装最小上下文 → 调 AI 端口 → 置信度门槛
 *   → 催收合规规约 → 聚合不变量 → 落库 → 发事件
 *
 * 任何一步失败都不会产生"半成品话术"；未通过合规校验的内容
 * 绝不会进入仓储，更不会下发到外呼系统。
 */
@Service
@RequiredArgsConstructor
public class CollectionScriptApplicationService {

    private final LoanRepository loanRepository;
    private final CollectionScriptDraftRepository draftRepository;
    private final CollectionScriptGenerator scriptGenerator;
    private final CollectionScriptPolicy scriptPolicy;
    private final DomainEventPublisher domainEventPublisher;

    /** 用例：为指定借据与阶段生成一份待审批话术草稿。 */
    @Transactional
    public String generate(String loanId, CollectionStage stage) {
        if (loanId == null || loanId.isBlank()) {
            throw new DomainException("借据号不能为空");
        }
        if (stage == null) {
            throw new DomainException("催收阶段不能为空");
        }
        // 加载借据：为话术提供逾期阶段/剩余本金等真实上下文；查不到直接失败，不生成"无依据"的话术
        Loan loan = loanRepository.find(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("借据不存在: " + loanId));
        LocalDate today = LocalDate.now();

        GeneratedCollectionScript generated = scriptGenerator.generate(new CollectionScriptGenerationRequest(
                loan.getId(),
                stage,
                loan.getPrincipal().amount().toPlainString(),
                loan.remainingPrincipal().amount().toPlainString(),
                loan.overdueAmount(today).amount().toPlainString(),
                loan.maxOverdueDays(today)));
        if (generated.confidence() < CollectionScriptDraft.MIN_CONFIDENCE) {
            throw new AiOutputInvalidException(
                    "AI 催收话术置信度不足（" + generated.confidence() + "），请人工撰写");
        }
        // 先合规、后聚合：违规话术直接拒绝，绝不落库
        scriptPolicy.assertCompliant(generated.script());

        CollectionScriptDraft draft = CollectionScriptDraft.generate(loanId, stage,
                generated.script(), generated.model());
        draftRepository.save(draft);
        domainEventPublisher.publishAll(draft.pullDomainEvents());
        return draft.getId();
    }

    /** 用例：合规审批通过（AI 不能自己批准自己的话术）。 */
    @Transactional
    public void approve(String draftId, String reviewer) {
        CollectionScriptDraft draft = load(draftId);
        draft.approve(reviewer);
        draftRepository.save(draft);
        domainEventPublisher.publishAll(draft.pullDomainEvents());
    }

    /** 用例：人工驳回，并记录原因用于提示词与规则迭代。 */
    @Transactional
    public void reject(String draftId, String reviewer, String reason) {
        CollectionScriptDraft draft = load(draftId);
        draft.reject(reviewer, reason);
        draftRepository.save(draft);
        domainEventPublisher.publishAll(draft.pullDomainEvents());
    }

    /** 查询单份话术草稿（合规审批工作台使用）。 */
    public CollectionScriptDraft get(String draftId) {
        return load(draftId);
    }

    private CollectionScriptDraft load(String draftId) {
        return draftRepository.find(draftId)
                .orElseThrow(() -> new ResourceNotFoundException("催收话术草稿不存在: " + draftId));
    }
}
