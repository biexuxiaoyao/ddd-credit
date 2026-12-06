package com.example.credit.domain.loan.strategy;

import com.example.credit.domain.loan.InstallmentPlan;
import com.example.credit.domain.shared.model.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 等额本息策略测试——核心不变量：∑期次本金 == 发放本金；每期总供恒定（末期尾差调整）。 */
class AnnuityStrategyTest {

    private final AnnuityStrategy strategy = new AnnuityStrategy();

    @Test
    void 本金合计等于发放本金_不变量() {
        List<InstallmentPlan> plan = strategy.generatePlan(Money.ofYuan("120000"),
                new BigDecimal("0.072"), 12, LocalDate.now().plusMonths(1));
        Money principalSum = plan.stream().map(InstallmentPlan::principal)
                .reduce(Money.zero(), Money::add);
        assertEquals(Money.ofYuan("120000.00"), principalSum);
    }

    @Test
    void 每期总供恒定() {
        List<InstallmentPlan> plan = strategy.generatePlan(Money.ofYuan("120000"),
                new BigDecimal("0.072"), 12, LocalDate.now().plusMonths(1));
        Money first = plan.get(0).total();
        for (InstallmentPlan p : plan) {
            assertEquals(first.amount(), p.total().amount(), "第" + p.seqNo() + "期总供应恒为月供");
        }
    }

    @Test
    void 月供符合等额本息公式() {
        // P=120000, r=0.006, n=12 → M = 120000×0.006×1.006^12/(1.006^12−1) ≈ 10394.27
        List<InstallmentPlan> plan = strategy.generatePlan(Money.ofYuan("120000"),
                new BigDecimal("0.072"), 12, LocalDate.now().plusMonths(1));
        Money monthly = plan.get(0).total();
        assertTrue(monthly.amount().compareTo(new BigDecimal("10394.00")) > 0);
        assertTrue(monthly.amount().compareTo(new BigDecimal("10395.00")) < 0);
    }

    @Test
    void 利息逐期递减_本金逐期递增() {
        List<InstallmentPlan> plan = strategy.generatePlan(Money.ofYuan("120000"),
                new BigDecimal("0.072"), 12, LocalDate.now().plusMonths(1));
        for (int i = 1; i < plan.size(); i++) {
            assertTrue(plan.get(i).interest().amount().compareTo(plan.get(i - 1).interest().amount()) < 0);
            assertTrue(plan.get(i).principal().amount().compareTo(plan.get(i - 1).principal().amount()) > 0);
        }
    }

    @Test
    void 期数与应还日期正确() {
        LocalDate firstDue = LocalDate.of(2026, 1, 20);
        List<InstallmentPlan> plan = strategy.generatePlan(Money.ofYuan("50000"),
                new BigDecimal("0.072"), 12, firstDue);
        assertEquals(12, plan.size());
        assertEquals(firstDue, plan.get(0).dueDate());
        assertEquals(firstDue.plusMonths(11), plan.get(11).dueDate());
    }
}
