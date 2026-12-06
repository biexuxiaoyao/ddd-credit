package com.example.credit.domain.loan.strategy;

import com.example.credit.domain.loan.InstallmentPlan;
import com.example.credit.domain.shared.model.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 等额本金策略测试。 */
class EqualPrincipalStrategyTest {

    private final EqualPrincipalStrategy strategy = new EqualPrincipalStrategy();

    @Test
    void 本金合计等于发放本金() {
        List<InstallmentPlan> plan = strategy.generatePlan(Money.ofYuan("120000"),
                new BigDecimal("0.072"), 12, LocalDate.now().plusMonths(1));
        assertEquals(Money.ofYuan("120000.00"),
                plan.stream().map(InstallmentPlan::principal).reduce(Money.zero(), Money::add));
    }

    @Test
    void 每期本金固定_月供逐期递减() {
        List<InstallmentPlan> plan = strategy.generatePlan(Money.ofYuan("120000"),
                new BigDecimal("0.072"), 12, LocalDate.now().plusMonths(1));
        for (int i = 1; i < plan.size(); i++) {
            assertEquals(plan.get(0).principal().amount(), plan.get(i).principal().amount(), "非末期本金应固定");
            assertTrue(plan.get(i).total().amount().compareTo(plan.get(i - 1).total().amount()) < 0,
                    "月供应逐期递减");
        }
    }
}
