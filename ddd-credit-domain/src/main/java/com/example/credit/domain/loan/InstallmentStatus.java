package com.example.credit.domain.loan;

/** 期次状态。 */
public enum InstallmentStatus {

    UNPAID("未还"),
    PARTIAL("部分还款"),
    PAID("已结清");

    private final String description;

    InstallmentStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
