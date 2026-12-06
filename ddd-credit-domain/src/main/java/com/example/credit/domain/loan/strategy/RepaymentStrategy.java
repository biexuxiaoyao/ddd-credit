package com.example.credit.domain.loan.strategy;

import com.example.credit.domain.loan.InstallmentPlan;
import com.example.credit.domain.loan.RepaymentType;
import com.example.credit.domain.shared.model.Money;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 还款计划生成策略（GoF 策略模式）：
 * 三种还款方式的计算公式彼此独立且可能新增（如等比递增），
 * 用策略隔离变化点；领域服务/工厂按 RepaymentType 选择策略。
 */
public interface RepaymentStrategy {

    RepaymentType type();

    /**
     * @param principal    本金
     * @param annualRate   年利率（如 0.072）
     * @param termMonths   期数（月）
     * @param firstDueDate 首期还款日
     */
    List<InstallmentPlan> generatePlan(Money principal, BigDecimal annualRate, int termMonths, LocalDate firstDueDate);
}
