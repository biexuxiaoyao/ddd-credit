package com.example.credit.domain.risk;

import com.example.credit.domain.shared.model.Money;

import java.math.BigDecimal;

/**
 * 风控上下文：规则依赖的外部能力以端口形式传入。
 * 领域规则不直接依赖基础设施（征信机构 SDK、黑名单存储）——依赖倒置。
 */
public record RiskContext(BlacklistChecker blacklist, CreditBureauPort bureau,
                          MonthlyPaymentEstimator estimator, BigDecimal benchmarkAnnualRate) {

    /** 黑名单检查端口（实现在基础设施层：布隆过滤器 + 缓存 + precise 查询）。 */
    public interface BlacklistChecker {
        boolean contains(String idCard);
    }

    /** 月供估算端口（等额本息估算，由还款策略实现类提供）。 */
    public interface MonthlyPaymentEstimator {
        Money estimateMonthlyPayment(Money principal, BigDecimal annualRate, int termMonths);
    }
}
