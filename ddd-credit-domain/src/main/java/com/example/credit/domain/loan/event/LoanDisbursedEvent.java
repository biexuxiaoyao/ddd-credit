package com.example.credit.domain.loan.event;

import com.example.credit.domain.loan.RepaymentType;
import com.example.credit.domain.shared.event.AbstractDomainEvent;
import com.example.credit.domain.shared.model.Money;
import lombok.Getter;

import java.time.Instant;

/** 放款成功事件（集成事件：通知资金方对账/短信通知）。 */
@Getter
public class LoanDisbursedEvent extends AbstractDomainEvent {

    private final String loanNo;
    private final String customerId;
    private final Money principal;
    private final RepaymentType repaymentType;
    private final Instant disbursedAt;

    public LoanDisbursedEvent(String loanNo, String customerId, Money principal,
                              RepaymentType repaymentType, Instant disbursedAt) {
        this.loanNo = loanNo;
        this.customerId = customerId;
        this.principal = principal;
        this.repaymentType = repaymentType;
        this.disbursedAt = disbursedAt;
    }
}
