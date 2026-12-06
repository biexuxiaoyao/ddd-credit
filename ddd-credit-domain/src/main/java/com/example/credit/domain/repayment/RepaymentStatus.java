package com.example.credit.domain.repayment;

/** 还款交易状态。 */
public enum RepaymentStatus {

    PROCESSING("处理中"),
    SUCCEEDED("成功"),
    REVERSED("已冲正");

    private final String description;

    RepaymentStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
