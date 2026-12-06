package com.example.credit.domain.collection.script.event;

import com.example.credit.domain.collection.script.CollectionStage;
import com.example.credit.domain.shared.event.AbstractDomainEvent;
import lombok.Getter;

/** 催收话术已人工审批通过：只有通过后，话术才允许下发到催收工作台使用。 */
@Getter
public class CollectionScriptApprovedEvent extends AbstractDomainEvent {

    private final String draftId;
    private final String loanId;
    private final CollectionStage stage;
    private final String reviewer;

    public CollectionScriptApprovedEvent(String draftId, String loanId, CollectionStage stage, String reviewer) {
        this.draftId = draftId;
        this.loanId = loanId;
        this.stage = stage;
        this.reviewer = reviewer;
    }
}
