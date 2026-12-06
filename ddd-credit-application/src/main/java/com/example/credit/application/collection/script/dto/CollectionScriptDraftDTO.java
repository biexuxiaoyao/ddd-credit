package com.example.credit.application.collection.script.dto;

import com.example.credit.domain.collection.script.CollectionScriptDraft;

import java.time.Instant;

/** 催收话术草稿查询结果（合规审批工作台）。 */
public record CollectionScriptDraftDTO(String draftId, String loanId, String stage, String stageDesc,
                                       String script, String status, String statusDesc, String model,
                                       String reviewer, String rejectReason, Instant createdAt) {

    public static CollectionScriptDraftDTO from(CollectionScriptDraft draft) {
        return new CollectionScriptDraftDTO(
                draft.getId(),
                draft.getLoanId(),
                draft.getStage().name(),
                draft.getStage().getDescription(),
                draft.getScript(),
                draft.getStatus().name(),
                draft.getStatus().getDescription(),
                draft.getModel(),
                draft.getReviewer(),
                draft.getRejectReason(),
                draft.getCreatedAt());
    }
}
