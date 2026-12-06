package com.example.credit.domain.repayment.event;

import com.example.credit.domain.repayment.AllocationItem;
import com.example.credit.domain.shared.event.AbstractDomainEvent;
import com.example.credit.domain.shared.model.Money;
import lombok.Getter;

import java.util.List;

/** 还款成功事件：授信额度上下文据此释放额度（释放额=归还本金，利息不释放额度）。 */
@Getter
public class RepaymentAllocatedEvent extends AbstractDomainEvent {

    private final String repayNo;
    private final String loanNo;
    private final String customerId;
    private final Money releasedPrincipal;

    public RepaymentAllocatedEvent(String repayNo, String loanNo, String customerId, Money releasedPrincipal) {
        this.repayNo = repayNo;
        this.loanNo = loanNo;
        this.customerId = customerId;
        this.releasedPrincipal = releasedPrincipal;
    }
}
