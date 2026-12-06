package com.example.credit.domain.risk;

import com.example.credit.domain.application.CreditApplication;
import com.example.credit.domain.shared.model.Money;

import java.math.BigDecimal;

/**
 * 负债收入比（DTI）规则：
 * 预估月供(等额本息基准利率) / 月收入 ≤ 70% 为通过；50%~70% 区间提示人工复核（本实现简化为阈值）。
 * 月供估算通过 MonthlyPaymentEstimator 端口委托给还款策略（等额本息公式复用，避免两处实现漂移）。
 */
public class DebtIncomeRatioRule implements RiskRule {

    private static final BigDecimal MAX_RATIO = new BigDecimal("0.70");

    @Override
    public String name() {
        return "负债收入比";
    }

    @Override
    public boolean isSatisfiedBy(CreditApplication application, RiskContext context) {
        if (application.getMonthlyIncome() == null
                || application.getMonthlyIncome().amount().signum() <= 0) {
            return false;
        }
        Money estimated = context.estimator().estimateMonthlyPayment(
                application.getApplyAmount(), context.benchmarkAnnualRate(), application.getTermMonths());
        BigDecimal ratio = estimated.amount()
                .divide(application.getMonthlyIncome().amount(), 4, java.math.RoundingMode.HALF_UP);
        return ratio.compareTo(MAX_RATIO) <= 0;
    }

    @Override
    public String failureMessage() {
        return "预估月供超过月收入的70%，负债收入比不达标";
    }
}
