package com.example.credit.domain.risk;

import com.example.credit.domain.application.CreditApplication;

/**
 * 风控规则接口——规约（Specification）模式在风控场景的落地。
 * 规则可独立测试、可组合（规则链）、可配置启停。
 */
public interface RiskRule {

    String name();

    /** 规则校验：application 是申请数据，context 是规则依赖的外部能力（黑名单/征信）。 */
    boolean isSatisfiedBy(CreditApplication application, RiskContext context);

    default String failureMessage() {
        return "风控规则[" + name() + "]未通过";
    }
}
