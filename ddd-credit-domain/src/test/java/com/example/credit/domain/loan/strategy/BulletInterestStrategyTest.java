package com.example.credit.domain.loan.strategy;

import com.example.credit.domain.loan.InstallmentPlan;
import com.example.credit.domain.shared.model.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** 先息后本策略测试。 */
class BulletInterestStrategyTest {

    private final BulletInterestStrategy strategy = new BulletInterestStrategy();

    @Test
    void 前期只还利息_末期归还全部本金() {
        List<InstallmentPlan> plan = strategy.generatePlan(Money.ofYuan("100000"),
                new BigDecimal("0.072"), 12, LocalDate.now().plusMonths(1));
        for (int i = 0; i < plan.size() - 1; i++) {
            assertEquals(Money.zero(), plan.get(i).principal());
        }
        assertEquals(Money.ofYuan("100000.00"), plan.get(11).principal());
        // 利息恒定
        for (InstallmentPlan p : plan) {
            assertEquals(plan.get(0).interest().amount(), p.interest().amount());
        }
    }
}
