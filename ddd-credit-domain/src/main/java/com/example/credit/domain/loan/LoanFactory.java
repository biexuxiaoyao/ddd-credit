package com.example.credit.domain.loan;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicLong;

/** 借据工厂：生成借据号（幂等键），初始状态 DISBURSING。 */
public class LoanFactory {

    private static final AtomicLong SEQ = new AtomicLong();

    public Loan create(String customerId, String creditLineId, BigDecimal principal,
                       BigDecimal annualRate, int termMonths, RepaymentType repaymentType) {
        return new Loan("LN-" + SEQ.incrementAndGet(), customerId, creditLineId,
                new com.example.credit.domain.shared.model.Money(principal), annualRate, termMonths, repaymentType);
    }
}
