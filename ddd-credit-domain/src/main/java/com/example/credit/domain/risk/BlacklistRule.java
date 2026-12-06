package com.example.credit.domain.risk;

import com.example.credit.domain.application.CreditApplication;

/** 黑名单规则：命中即拒绝（黑名单查询本身是缓存穿透治理的实战场景）。 */
public class BlacklistRule implements RiskRule {

    @Override
    public String name() {
        return "黑名单";
    }

    @Override
    public boolean isSatisfiedBy(CreditApplication application, RiskContext context) {
        return !context.blacklist().contains(application.getIdCard());
    }

    @Override
    public String failureMessage() {
        return "申请人命中黑名单";
    }
}
