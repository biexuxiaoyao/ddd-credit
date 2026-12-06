package com.example.credit.domain.loan.event;

import com.example.credit.domain.shared.event.AbstractDomainEvent;
import lombok.Getter;

import java.time.Instant;

/** 借据结清事件。 */
@Getter
public class LoanSettledEvent extends AbstractDomainEvent {

    private final String loanNo;
    private final String customerId;
    private final Instant settledAt;

    public LoanSettledEvent(String loanNo, String customerId, Instant settledAt) {
        this.loanNo = loanNo;
        this.customerId = customerId;
        this.settledAt = settledAt;
    }
}
