package com.example.credit.domain.loan.strategy;

import com.example.credit.domain.loan.InstallmentPlan;
import com.example.credit.domain.loan.RepaymentType;
import com.example.credit.domain.shared.model.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 等额本金策略：每期归还固定本金，利息按【当期期初剩余本金】计算，月供逐期递减。
 * 不变量：∑期次本金 == 发放本金（末期并入尾差）。
 */
public class EqualPrincipalStrategy implements RepaymentStrategy {

    @Override
    public RepaymentType type() {
        return RepaymentType.EQUAL_PRINCIPAL;
    }

    @Override
    public List<InstallmentPlan> generatePlan(Money principal, BigDecimal annualRate, int termMonths,
                                              LocalDate firstDueDate) {
        BigDecimal monthlyRate = annualRate.divide(BigDecimal.valueOf(12), 12, RoundingMode.HALF_UP);
        Money principalPerMonth = new Money(principal.amount()
                .divide(BigDecimal.valueOf(termMonths), 2, RoundingMode.HALF_UP));
        List<InstallmentPlan> plans = new ArrayList<>();
        Money remaining = principal;
        for (int i = 1; i <= termMonths; i++) {
            // 期初剩余本金计息
            Money interestPart = new Money(remaining.amount().multiply(monthlyRate)
                    .setScale(2, RoundingMode.HALF_UP));
            Money principalPart;
            if (i == termMonths) {
                principalPart = remaining; // 尾差并入末期
            } else {
                principalPart = principalPerMonth;
                remaining = remaining.subtract(principalPart);
            }
            plans.add(new InstallmentPlan(i, firstDueDate.plusMonths(i - 1L), principalPart, interestPart));
        }
        return plans;
    }
}
