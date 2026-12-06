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
 * 等额本息策略。
 *
 * 公式：月供 M = P × r × (1+r)^n / ((1+r)^n − 1)，r = 年利率/12。
 * 每期：利息 = 剩余本金 × r；本金 = M − 利息；
 * 【末期尾差调整】：本金取"剩余全部本金"、利息 = M − 本金，保证 ∑本金 = P 且每期总供恒为 M。
 * 不变量（测试锚点）：∑期次本金 == 发放本金；每期总供（除末期外）== M。
 */
public class AnnuityStrategy implements RepaymentStrategy {

    @Override
    public RepaymentType type() {
        return RepaymentType.ANNUITY;
    }

    @Override
    public List<InstallmentPlan> generatePlan(Money principal, BigDecimal annualRate, int termMonths,
                                              LocalDate firstDueDate) {
        BigDecimal monthlyRate = annualRate.divide(BigDecimal.valueOf(12), 12, RoundingMode.HALF_UP);
        BigDecimal pow = BigDecimal.ONE.add(monthlyRate).pow(termMonths);
        BigDecimal monthlyAmount = principal.amount().multiply(monthlyRate).multiply(pow)
                .divide(pow.subtract(BigDecimal.ONE), 2, RoundingMode.HALF_UP);
        Money monthlyPayment = new Money(monthlyAmount);

        List<InstallmentPlan> plans = new ArrayList<>();
        Money remaining = principal;
        for (int i = 1; i <= termMonths; i++) {
            Money principalPart;
            Money interestPart;
            if (i == termMonths) {
                principalPart = remaining;
                interestPart = monthlyPayment.subtract(principalPart);
            } else {
                interestPart = new Money(remaining.amount().multiply(monthlyRate)
                        .setScale(2, RoundingMode.HALF_UP));
                principalPart = monthlyPayment.subtract(interestPart);
                remaining = remaining.subtract(principalPart);
            }
            plans.add(new InstallmentPlan(i, firstDueDate.plusMonths(i - 1L), principalPart, interestPart));
        }
        return plans;
    }
}
