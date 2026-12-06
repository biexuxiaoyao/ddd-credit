package com.example.credit.domain.loan;

import com.example.credit.domain.shared.model.Money;

import java.time.LocalDate;

/** 还款计划生成结果（工厂输出，用于组装期次实体）。 */
public record InstallmentPlan(int seqNo, LocalDate dueDate, Money principal, Money interest) {

    public Money total() {
        return principal.add(interest);
    }
}
