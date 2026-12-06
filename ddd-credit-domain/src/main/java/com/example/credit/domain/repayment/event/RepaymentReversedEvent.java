package com.example.credit.domain.repayment.event;

import com.example.credit.domain.shared.event.AbstractDomainEvent;
import com.example.credit.domain.shared.model.Money;
import lombok.Getter;

/** 还款冲正事件：授信额度上下文据此重新占用额度（补偿）。 */
@Getter
public class RepaymentReversedEvent extends AbstractDomainEvent {

    private final String repayNo;
    private final String loanNo;
    private final String customerId;
    private final Money reoccupiedPrincipal;

    public RepaymentReversedEvent(String repayNo, String loanNo, String customerId, Money reoccupiedPrincipal) {
        this.repayNo = repayNo;
        this.loanNo = loanNo;
        this.customerId = customerId;
        this.reoccupiedPrincipal = reoccupiedPrincipal;
    }
}
