package com.example.credit.domain.loan;

/** 还款方式（策略模式的业务枚举）。 */
public enum RepaymentType {

    ANNUITY("等额本息"),
    EQUAL_PRINCIPAL("等额本金"),
    BULLET_INTEREST("先息后本");

    private final String description;

    RepaymentType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
