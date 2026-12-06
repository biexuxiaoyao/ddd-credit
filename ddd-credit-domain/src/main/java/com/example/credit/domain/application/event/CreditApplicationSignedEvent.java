package com.example.credit.domain.application.event;

import com.example.credit.domain.shared.event.AbstractDomainEvent;
import com.example.credit.domain.shared.model.Money;
import lombok.Getter;

import java.math.BigDecimal;

/** 申请签约事件 → 授信额度上下文开户。 */
@Getter
public class CreditApplicationSignedEvent extends AbstractDomainEvent {

    private final String applicationNo;
    private final String customerId;
    private final String customerName;
    private final Money approvedAmount;
    private final BigDecimal annualRate;

    public CreditApplicationSignedEvent(String applicationNo, String customerId, String customerName,
                                        Money approvedAmount, BigDecimal annualRate) {
        this.applicationNo = applicationNo;
        this.customerId = customerId;
        this.customerName = customerName;
        this.approvedAmount = approvedAmount;
        this.annualRate = annualRate;
    }
}
