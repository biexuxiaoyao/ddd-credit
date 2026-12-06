package com.example.credit.domain.collection.script;

/** 催收话术草稿状态机：AI 生成后必须人工审批，审批通过前不得用于外呼/发送。 */
public enum CollectionScriptStatus {

    DRAFT("待审批"),
    APPROVED("已通过"),
    REJECTED("已驳回");

    private final String description;

    CollectionScriptStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
