package com.example.credit.domain.risk;

import com.example.credit.domain.application.CreditApplication;
import com.example.credit.domain.application.CreditApplicationStatus;
import com.example.credit.domain.loan.strategy.AnnuityStrategy;
import com.example.credit.domain.shared.model.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 风控规则链测试（不依赖 Spring/网络，规则即规约）。 */
class RiskRuleTest {

    private final AnnuityStrategy annuity = new AnnuityStrategy();
    private final BigDecimal benchmarkRate = new BigDecimal("0.072");

    private CreditApplication application(String idCard, LocalDate birthDate,
                                          String applyAmount, String monthlyIncome) {
        return CreditApplication.reconstitute("APP-1", "CU001", "张三", idCard, birthDate,
                Money.ofYuan(applyAmount), 12, Money.ofYuan(monthlyIncome), "消费",
                CreditApplicationStatus.RISK_REVIEWING, null, null, null, null);
    }

    @Test
    void 年龄规则_范围内通过() {
        AgeRule rule = new AgeRule();
        assertTrue(rule.isSatisfiedBy(application("X", LocalDate.now().minusYears(30), "50000", "20000"), null));
        assertFalse(rule.isSatisfiedBy(application("X", LocalDate.now().minusYears(19), "50000", "20000"), null));
    }

    @Test
    void 负债收入比规则_月供不超过收入70() {
        DebtIncomeRatioRule rule = new DebtIncomeRatioRule();
        // 月供约 4330（50000 本金 12 期 7.2%），月收入 20000 → DTI ≈ 0.22 通过
        assertTrue(rule.isSatisfiedBy(application("X", LocalDate.now().minusYears(30), "50000", "20000"),
                new RiskContext(null, null, (p, r, t) -> annuity.generatePlan(p, r, t, LocalDate.now().plusMonths(1)).get(0).total(), benchmarkRate)));
    }

    @Test
    void 负债收入比规则_收入过低拒绝() {
        DebtIncomeRatioRule rule = new DebtIncomeRatioRule();
        assertFalse(rule.isSatisfiedBy(application("X", LocalDate.now().minusYears(30), "50000", "5000"),
                new RiskContext(null, null, (p, r, t) -> annuity.generatePlan(p, r, t, LocalDate.now().plusMonths(1)).get(0).total(), benchmarkRate)));
    }

    @Test
    void 黑名单规则_命中拒绝() {
        BlacklistRule rule = new BlacklistRule();
        RiskContext context = new RiskContext(idCard -> true, null, null, null);
        assertFalse(rule.isSatisfiedBy(application("X", LocalDate.now().minusYears(30), "50000", "20000"), context));
    }

    @Test
    void 征信规则_低分拒绝() {
        CreditBureauRule rule = new CreditBureauRule();
        var context = new RiskContext(idCard -> false,
                idCard -> new CreditBureauPort.CreditReport(idCard, 550, false), null, null);
        assertFalse(rule.isSatisfiedBy(application("X", LocalDate.now().minusYears(30), "50000", "20000"), context));
    }

    @Test
    void 规则链_全部通过则批准_任一失败则拒绝() {
        RiskAssessmentService service = new RiskAssessmentService(java.util.List.of(
                new AgeRule(), new BlacklistRule(), new DebtIncomeRatioRule(), new CreditBureauRule()));
        var context = new RiskContext(idCard -> false,
                idCard -> new CreditBureauPort.CreditReport(idCard, 750, false),
                (p, r, t) -> annuity.generatePlan(p, r, t, LocalDate.now().plusMonths(1)).get(0).total(), benchmarkRate);
        var goodApp = application("GOOD", LocalDate.now().minusYears(30), "50000", "20000");
        assertEquals(RiskDecision.APPROVE, service.assess(goodApp, context).decision());
        var badApp = application("BAD", LocalDate.now().minusYears(19), "50000", "20000");
        var report = service.assess(badApp, context);
        assertEquals(RiskDecision.REJECT, report.decision());
        assertFalse(report.failedRules().isEmpty());
    }
}
