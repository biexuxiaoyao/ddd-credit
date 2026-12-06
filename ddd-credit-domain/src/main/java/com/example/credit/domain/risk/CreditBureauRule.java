package com.example.credit.domain.risk;

import com.example.credit.domain.application.CreditApplication;

/** 征信规则：评分 ≥ 600 且无当前逾期记录。 */
public class CreditBureauRule implements RiskRule {

    private static final int MIN_SCORE = 600;

    @Override
    public String name() {
        return "征信评分";
    }

    @Override
    public boolean isSatisfiedBy(CreditApplication application, RiskContext context) {
        var report = context.bureau().query(application.getIdCard());
        return report.score() >= MIN_SCORE && !report.overdueRecord();
    }

    @Override
    public String failureMessage() {
        return "征信评分低于600或存在逾期记录";
    }
}
