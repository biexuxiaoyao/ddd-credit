package com.example.credit.domain.collection.script.event;

import com.example.credit.domain.collection.script.CollectionStage;
import com.example.credit.domain.shared.event.AbstractDomainEvent;
import lombok.Getter;

/** 催收话术草稿已生成：供合规审计与模型质量看板订阅。 */
@Getter
public class CollectionScriptGeneratedEvent extends AbstractDomainEvent {

    private final String draftId;
    private final String loanId;
    private final CollectionStage stage;
    private final String model;

    public CollectionScriptGeneratedEvent(String draftId, String loanId, CollectionStage stage, String model) {
        this.draftId = draftId;
        this.loanId = loanId;
        this.stage = stage;
        this.model = model;
    }
}
