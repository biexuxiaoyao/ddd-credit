package com.example.credit.domain.collection.script;

/**
 * 催收阶段（行业常用 M1/M2/M3 口径，简化版）。
 *
 * 阶段是话术生成的输入上下文：不同阶段的话术强度、协商空间不同，
 * 但合规底线（不得威胁、不得冒充公检法、不得骚扰第三人）完全一致。
 */
public enum CollectionStage {

    M1("M1：逾期 1~30 天（提醒为主）"),
    M2("M2：逾期 31~60 天（协商为主）"),
    M3("M3：逾期 61 天以上（升级处理）");

    private final String description;

    CollectionStage(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
