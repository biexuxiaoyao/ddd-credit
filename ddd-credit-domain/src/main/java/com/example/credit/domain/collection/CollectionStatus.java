package com.example.credit.domain.collection;

/** 催收任务状态。 */
public enum CollectionStatus {

    OPEN("催收中"),
    CLOSED("已结案");

    private final String description;

    CollectionStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
