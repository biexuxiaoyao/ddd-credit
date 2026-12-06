package com.example.credit.domain.risk;

import com.example.credit.domain.application.CreditApplication;

import java.time.LocalDate;

/** 年龄规则：22~60 周岁。 */
public class AgeRule implements RiskRule {

    @Override
    public String name() {
        return "年龄准入";
    }

    @Override
    public boolean isSatisfiedBy(CreditApplication application, RiskContext context) {
        if (application.getBirthDate() == null) {
            return false;
        }
        int age = LocalDate.now().getYear() - application.getBirthDate().getYear();
        return age >= 22 && age <= 60;
    }

    @Override
    public String failureMessage() {
        return "年龄不在 22~60 周岁准入范围";
    }
}
