package com.example.credit.domain.application;

/** 授信申请状态机（贷前主流程）。 */
public enum CreditApplicationStatus {

    DRAFT("草稿"),
    SUBMITTED("已提交"),
    RISK_REVIEWING("风控审核中"),
    APPROVED("审批通过"),
    REJECTED("已拒绝"),
    SIGNED("已签约");

    private final String description;

    CreditApplicationStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
