package com.example.credit.domain.application.event;

import com.example.credit.domain.shared.event.AbstractDomainEvent;
import com.example.credit.domain.shared.model.Money;
import lombok.Getter;

import java.math.BigDecimal;

/** 申请审批通过事件。 */
@Getter
public class CreditApplicationApprovedEvent extends AbstractDomainEvent {

    private final String applicationNo;
    private final String customerId;
    private final Money approvedAmount;
    private final BigDecimal annualRate;
    private final int termMonths;

    public CreditApplicationApprovedEvent(String applicationNo, String customerId,
                                          Money approvedAmount, BigDecimal annualRate, int termMonths) {
        this.applicationNo = applicationNo;
        this.customerId = customerId;
        this.approvedAmount = approvedAmount;
        this.annualRate = annualRate;
        this.termMonths = termMonths;
    }
}
