package com.example.credit.domain.risk;

import com.example.credit.domain.application.CreditApplication;

import java.util.ArrayList;
import java.util.List;

/**
 * 风控评估领域服务：按序执行规则链，全部通过 → APPROVE；任一失败 → REJECT（附原因）。
 *
 * 为什么是领域服务而不是聚合方法？
 * 规则链是"跨多个规则对象 + 外部上下文"的编排，不属于任何单个聚合；
 * 同时它又是纯领域逻辑（不含事务/存储）——这正是领域服务的定位。
 */
public class RiskAssessmentService {

    private final List<RiskRule> rules;

    public RiskAssessmentService(List<RiskRule> rules) {
        this.rules = List.copyOf(rules);
    }

    public RiskReport assess(CreditApplication application, RiskContext context) {
        List<String> passed = new ArrayList<>();
        List<String> failed = new ArrayList<>();
        for (RiskRule rule : rules) {
            if (rule.isSatisfiedBy(application, context)) {
                passed.add(rule.name());
            } else {
                failed.add(rule.failureMessage());
            }
        }
        RiskDecision decision = failed.isEmpty() ? RiskDecision.APPROVE : RiskDecision.REJECT;
        return new RiskReport(application.getId(), decision, passed, failed);
    }
}
