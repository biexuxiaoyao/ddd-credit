package com.example.credit.domain.creditline;

import com.example.credit.domain.shared.DomainException;

/** 授信额度不足异常。 */
public class InsufficientCreditException extends DomainException {

    public InsufficientCreditException(String customerId, String available, String required) {
        super("客户[" + customerId + "]可用额度不足：可用" + available + "，需占用" + required);
    }
}
