package com.example.credit.domain.loan.event;

import com.example.credit.domain.shared.event.AbstractDomainEvent;
import com.example.credit.domain.shared.model.Money;
import lombok.Getter;

import java.time.LocalDate;

/** 期次逾期事件（贷后催收上下文据此建催收任务）。 */
@Getter
public class InstallmentOverdueEvent extends AbstractDomainEvent {

    private final String loanNo;
    private final String customerId;
    private final int seqNo;
    private final int overdueDays;
    private final Money overdueAmount;
    private final LocalDate asOf;

    public InstallmentOverdueEvent(String loanNo, String customerId, int seqNo,
                                   int overdueDays, Money overdueAmount, LocalDate asOf) {
        this.loanNo = loanNo;
        this.customerId = customerId;
        this.seqNo = seqNo;
        this.overdueDays = overdueDays;
        this.overdueAmount = overdueAmount;
        this.asOf = asOf;
    }
}
