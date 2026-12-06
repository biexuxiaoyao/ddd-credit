package com.example.credit.domain.risk.summary;

import com.example.credit.domain.shared.DomainException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 风险摘要合规规约：PII、决策词、规则白名单。 */
class RiskSummaryPolicyTest {

    private final RiskSummaryPolicy policy = new RiskSummaryPolicy();

    private static final String VALID_SUMMARY =
            "申请人申请金额 50000 元、期限 12 个月，月收入 15000 元；规则 R-DTI 提示负债收入比需关注，"
                    + "R-AGE 在准入区间内，建议审批人结合征信明细与人工调查复核。";

    @Test
    void 合规摘要通过() {
        assertDoesNotThrow(() -> policy.assertCompliant(VALID_SUMMARY, List.of("R-DTI", "R-AGE")));
    }

    @Test
    void 出现身份证号被拒绝() {
        String summary = "申请人身份证 110101199001011234 已核验，规则 R-AGE 在准入区间内，建议人工复核。";
        assertThrows(DomainException.class, () -> policy.assertCompliant(summary, List.of("R-AGE")));
        assertTrue(policy.violations(summary, List.of("R-AGE")).stream()
                .anyMatch(v -> v.contains("身份证号")));
    }

    @Test
    void 出现手机号被拒绝() {
        String summary = "申请人联系电话 13800138000，规则 R-DTI 提示负债收入比需关注，建议人工复核。";
        assertThrows(DomainException.class, () -> policy.assertCompliant(summary, List.of("R-DTI")));
        assertTrue(policy.violations(summary, List.of("R-DTI")).stream()
                .anyMatch(v -> v.contains("手机号")));
    }

    @Test
    void 出现银行卡号被拒绝() {
        String summary = "还款账户 6222021234567890123 已绑定，规则 R-CREDIT_BUREAU 存在逾期提示，建议人工复核。";
        assertThrows(DomainException.class, () -> policy.assertCompliant(summary, List.of("R-CREDIT_BUREAU")));
        assertTrue(policy.violations(summary, List.of("R-CREDIT_BUREAU")).stream()
                .anyMatch(v -> v.contains("银行卡号")));
    }

    @Test
    void 出现决策性表述被拒绝() {
        String summary = "申请材料完整，规则 R-DTI 通过，建议批准该笔贷款，后续补充合同资料。";
        assertThrows(DomainException.class, () -> policy.assertCompliant(summary, List.of("R-DTI")));
        assertTrue(policy.violations(summary, List.of("R-DTI")).stream()
                .anyMatch(v -> v.contains("决策性表述")));
    }

    @Test
    void 出现拒绝类决策表述被拒绝() {
        assertThrows(DomainException.class, () -> policy.assertCompliant(
                "规则 R-BLACKLIST 命中，建议拒绝本次申请并记录原因。", List.of("R-BLACKLIST")));
        assertThrows(DomainException.class, () -> policy.assertCompliant(
                "规则 R-BLACKLIST 命中，建议拒贷并记录原因。", List.of("R-BLACKLIST")));
    }

    @Test
    void 同意放款与不予通过等决策表述也被拒绝() {
        assertThrows(DomainException.class, () -> policy.assertCompliant(
                "规则 R-DTI 达标，建议同意放款并安排签约。", List.of("R-DTI")));
        assertThrows(DomainException.class, () -> policy.assertCompliant(
                "申请材料不足，本次不予通过，请补充材料。", List.of("R-CREDIT_BUREAU")));
    }

    @Test
    void 编造规则code被拒绝() {
        assertThrows(DomainException.class,
                () -> policy.assertCompliant(VALID_SUMMARY, List.of("R-DTI", "R-FAKE")));
    }

    @Test
    void 未引用规则被拒绝() {
        assertThrows(DomainException.class, () -> policy.assertCompliant(VALID_SUMMARY, List.of()));
    }
}
