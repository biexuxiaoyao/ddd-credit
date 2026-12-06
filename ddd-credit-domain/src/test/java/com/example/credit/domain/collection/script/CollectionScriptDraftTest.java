package com.example.credit.domain.collection.script;

import com.example.credit.domain.collection.script.event.CollectionScriptApprovedEvent;
import com.example.credit.domain.collection.script.event.CollectionScriptGeneratedEvent;
import com.example.credit.domain.shared.DomainException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 催收话术聚合：长度、阶段、状态机与审批人。 */
class CollectionScriptDraftTest {

    private static final String VALID_SCRIPT =
            "您好，这里是XX消费金融客服中心，请尽快通过官方渠道完成本期还款，如有困难请联系客服协商。";

    private CollectionScriptDraft validDraft() {
        return CollectionScriptDraft.generate("LN-1", CollectionStage.M1, VALID_SCRIPT, "mock-deterministic");
    }

    @Test
    void 生成后处于待审批状态并发布事件() {
        CollectionScriptDraft draft = validDraft();

        assertEquals(CollectionScriptStatus.DRAFT, draft.getStatus());
        assertEquals("LN-1", draft.getLoanId());
        assertEquals(CollectionStage.M1, draft.getStage());
        assertEquals("mock-deterministic", draft.getModel());
        var events = draft.pullDomainEvents();
        assertEquals(1, events.size());
        assertInstanceOf(CollectionScriptGeneratedEvent.class, events.get(0));
    }

    @Test
    void 借据号为空被拒绝() {
        assertThrows(DomainException.class, () -> CollectionScriptDraft.generate(
                " ", CollectionStage.M1, VALID_SCRIPT, "mock"));
    }

    @Test
    void 催收阶段为空被拒绝() {
        assertThrows(DomainException.class, () -> CollectionScriptDraft.generate(
                "LN-1", null, VALID_SCRIPT, "mock"));
    }

    @Test
    void 话术过短或过长被拒绝() {
        assertThrows(DomainException.class, () -> CollectionScriptDraft.generate(
                "LN-1", CollectionStage.M1, "请尽快还款", "mock"));
        assertThrows(DomainException.class, () -> CollectionScriptDraft.generate(
                "LN-1", CollectionStage.M1, "话".repeat(301), "mock"));
    }

    @Test
    void 审批通过后状态变更且不可重复审批() {
        CollectionScriptDraft draft = validDraft();
        draft.pullDomainEvents();

        draft.approve("alice");

        assertEquals(CollectionScriptStatus.APPROVED, draft.getStatus());
        assertEquals("alice", draft.getReviewer());
        assertInstanceOf(CollectionScriptApprovedEvent.class, draft.pullDomainEvents().get(0));
        assertThrows(DomainException.class, () -> draft.approve("bob"));
    }

    @Test
    void 驳回必须填写原因() {
        CollectionScriptDraft draft = validDraft();

        assertThrows(DomainException.class, () -> draft.reject("alice", " "));
        draft.reject("alice", "话术语气过强");

        assertEquals(CollectionScriptStatus.REJECTED, draft.getStatus());
        assertEquals("话术语气过强", draft.getRejectReason());
        assertThrows(DomainException.class, () -> draft.approve("bob"));
    }

    @Test
    void 审批人必填() {
        CollectionScriptDraft draft = validDraft();
        assertThrows(DomainException.class, () -> draft.approve(" "));
        assertThrows(DomainException.class, () -> draft.reject(null, "原因"));
    }
}
