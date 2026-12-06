package com.example.credit.domain.loan.strategy;

import com.example.credit.domain.loan.InstallmentPlan;
import com.example.credit.domain.loan.RepaymentType;
import com.example.credit.domain.shared.model.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** 先息后本策略：每期只还利息，末期一次性归还全部本金。 */
public class BulletInterestStrategy implements RepaymentStrategy {

    @Override
    public RepaymentType type() {
        return RepaymentType.BULLET_INTEREST;
    }

    @Override
    public List<InstallmentPlan> generatePlan(Money principal, BigDecimal annualRate, int termMonths,
                                              LocalDate firstDueDate) {
        BigDecimal monthlyRate = annualRate.divide(BigDecimal.valueOf(12), 12, RoundingMode.HALF_UP);
        Money monthlyInterest = new Money(principal.amount().multiply(monthlyRate)
                .setScale(2, RoundingMode.HALF_UP));
        List<InstallmentPlan> plans = new ArrayList<>();
        for (int i = 1; i <= termMonths; i++) {
            Money principalPart = (i == termMonths) ? principal : Money.zero();
            plans.add(new InstallmentPlan(i, firstDueDate.plusMonths(i - 1L), principalPart, monthlyInterest));
        }
        return plans;
    }
}
