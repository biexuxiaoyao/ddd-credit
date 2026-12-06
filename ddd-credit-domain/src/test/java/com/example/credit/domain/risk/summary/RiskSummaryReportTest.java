package com.example.credit.domain.risk.summary;

import com.example.credit.domain.risk.summary.event.RiskSummaryAttachedEvent;
import com.example.credit.domain.risk.summary.event.RiskSummaryGeneratedEvent;
import com.example.credit.domain.shared.DomainException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 风险摘要聚合：长度、规则引用、置信度、状态机与操作人。 */
class RiskSummaryReportTest {

    private static final String VALID_SUMMARY =
            "申请人申请金额 50000 元、期限 12 个月，月收入 15000 元；规则 R-DTI 提示负债收入比需关注，"
                    + "R-AGE 在准入区间内，建议审批人结合征信明细与人工调查复核。";

    private RiskSummaryReport validReport() {
        return RiskSummaryReport.generate("APP-1", VALID_SUMMARY,
                List.of("R-DTI", "R-AGE"), RiskLevel.MEDIUM, 0.9, "mock-deterministic");
    }

    @Test
    void 生成后处于待处理状态并发布事件() {
        RiskSummaryReport report = validReport();

        assertEquals(RiskSummaryStatus.DRAFT, report.getStatus());
        assertEquals("APP-1", report.getApplicationId());
        assertEquals(List.of("R-DTI", "R-AGE"), report.getRuleCodes());
        assertEquals(RiskLevel.MEDIUM, report.getSuggestedRiskLevel());
        var events = report.pullDomainEvents();
        assertEquals(1, events.size());
        assertInstanceOf(RiskSummaryGeneratedEvent.class, events.get(0));
    }

    @Test
    void 摘要长度少于30字被拒绝() {
        assertThrows(DomainException.class, () -> RiskSummaryReport.generate("APP-1",
                "规则 R-DTI 提示关注", List.of("R-DTI"), RiskLevel.MEDIUM, 0.9, "mock"));
    }

    @Test
    void 摘要长度超过500字被拒绝() {
        assertThrows(DomainException.class, () -> RiskSummaryReport.generate("APP-1",
                "摘".repeat(501), List.of("R-DTI"), RiskLevel.MEDIUM, 0.9, "mock"));
    }

    @Test
    void 未引用任何规则被拒绝() {
        assertThrows(DomainException.class, () -> RiskSummaryReport.generate("APP-1",
                VALID_SUMMARY, List.of(), RiskLevel.MEDIUM, 0.9, "mock"));
    }

    @Test
    void 引用白名单外规则被拒绝() {
        assertThrows(DomainException.class, () -> RiskSummaryReport.generate("APP-1",
                VALID_SUMMARY, List.of("R-DTI", "R-FAKE"), RiskLevel.MEDIUM, 0.9, "mock"));
    }

    @Test
    void 置信度越界被拒绝() {
        assertThrows(DomainException.class, () -> RiskSummaryReport.generate("APP-1",
                VALID_SUMMARY, List.of("R-DTI"), RiskLevel.MEDIUM, 1.2, "mock"));
        assertThrows(DomainException.class, () -> RiskSummaryReport.generate("APP-1",
                VALID_SUMMARY, List.of("R-DTI"), RiskLevel.MEDIUM, -0.1, "mock"));
    }

    @Test
    void 采用后状态变更且不可重复处理() {
        RiskSummaryReport report = validReport();
        report.pullDomainEvents();

        report.attach("alice");

        assertEquals(RiskSummaryStatus.ATTACHED, report.getStatus());
        assertEquals("alice", report.getReviewer());
        assertInstanceOf(RiskSummaryAttachedEvent.class, report.pullDomainEvents().get(0));
        assertThrows(DomainException.class, () -> report.attach("bob"));
    }

    @Test
    void 忽略必须填写原因() {
        RiskSummaryReport report = validReport();

        assertThrows(DomainException.class, () -> report.dismiss("alice", " "));
        report.dismiss("alice", "摘要未覆盖真实风险点");

        assertEquals(RiskSummaryStatus.DISMISSED, report.getStatus());
        assertEquals("摘要未覆盖真实风险点", report.getRejectReason());
        assertThrows(DomainException.class, () -> report.attach("bob"));
    }

    @Test
    void 操作人必填() {
        RiskSummaryReport report = validReport();
        assertThrows(DomainException.class, () -> report.attach(" "));
        assertThrows(DomainException.class, () -> report.dismiss(null, "原因"));
    }
}
