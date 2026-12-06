package com.example.credit.domain.creditline;

/** 授信额度状态。 */
public enum CreditLineStatus {

    ACTIVE("生效中"),
    FROZEN("已冻结"),
    CLOSED("已关闭");

    private final String description;

    CreditLineStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
