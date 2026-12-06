package com.example.credit.domain.loan;

/** 借据状态机：放款中 → 还款中 → 已结清 / 已核销。逾期为【派生状态】（由期次推算，见 README）。 */
public enum LoanStatus {

    DISBURSING("放款中"),
    DISBURSED("还款中"),
    SETTLED("已结清"),
    WRITE_OFF("已核销");

    private final String description;

    LoanStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
