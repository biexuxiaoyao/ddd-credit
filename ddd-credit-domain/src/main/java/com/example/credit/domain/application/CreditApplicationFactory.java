package com.example.credit.domain.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicLong;

/** 授信申请工厂。 */
public class CreditApplicationFactory {

    private static final AtomicLong SEQ = new AtomicLong();

    public CreditApplication create(String customerId, String customerName, String idCard, LocalDate birthDate,
                                    BigDecimal applyAmount, int termMonths, BigDecimal monthlyIncome, String purpose) {
        return new CreditApplication("APP-" + SEQ.incrementAndGet(), customerId, customerName, idCard,
                birthDate, new com.example.credit.domain.shared.model.Money(applyAmount), termMonths,
                new com.example.credit.domain.shared.model.Money(monthlyIncome), purpose);
    }
}
