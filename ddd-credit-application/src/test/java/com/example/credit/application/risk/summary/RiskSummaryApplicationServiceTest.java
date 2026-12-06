package com.example.credit.application.risk.summary;

import com.example.credit.application.ai.AiOutputInvalidException;
import com.example.credit.domain.application.CreditApplication;
import com.example.credit.domain.application.CreditApplicationFactory;
import com.example.credit.domain.application.CreditApplicationRepository;
import com.example.credit.domain.risk.summary.RiskLevel;
import com.example.credit.domain.risk.summary.RiskSummaryPolicy;
import com.example.credit.domain.risk.summary.RiskSummaryReport;
import com.example.credit.domain.risk.summary.RiskSummaryReportRepository;
import com.example.credit.domain.risk.summary.RiskSummaryStatus;
import com.example.credit.domain.risk.summary.event.RiskSummaryAttachedEvent;
import com.example.credit.domain.shared.DomainException;
import com.example.credit.domain.shared.ResourceNotFoundException;
import com.example.credit.domain.shared.event.DomainEvent;
import com.example.credit.domain.shared.event.DomainEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 应用服务编排：AI → 合规 → 聚合 → 落库 → 事件，任一步失败都不留脏数据。 */
class RiskSummaryApplicationServiceTest {

    private static final String VALID_SUMMARY =
            "申请人申请金额 50000 元、期限 12 个月，月收入 15000 元；规则 R-DTI 提示负债收入比需关注，"
                    + "R-AGE 在准入区间内，建议审批人结合征信明细与人工调查复核。";

    private FakeApplicationRepository applications;
    private FakeReportRepository reports;
    private RecordingPublisher publisher;
    private StubGenerator generator;
    private RiskSummaryApplicationService service;
    private String applicationId;

    @BeforeEach
    void setUp() {
        CreditApplication application = new CreditApplicationFactory().create(
                "C-1", "张三", "110101199001011234", LocalDate.of(1990, 1, 1),
                new BigDecimal("50000"), 12, new BigDecimal("15000"), "装修");
        applications = new FakeApplicationRepository(application);
        reports = new FakeReportRepository();
        publisher = new RecordingPublisher();
        generator = new StubGenerator();
        service = new RiskSummaryApplicationService(applications, reports, generator,
                new RiskSummaryPolicy(), publisher);
        applicationId = application.getId();
    }

    @Test
    void 生成摘要时携带进件上下文并落库发事件() {
        String reportId = service.generate(applicationId);

        RiskSummaryReport report = reports.find(reportId).orElseThrow();
        assertEquals(RiskSummaryStatus.DRAFT, report.getStatus());
        assertEquals(applicationId, report.getApplicationId());
        assertEquals("50000.00", generator.lastRequest.applyAmount());
        assertEquals("15000.00", generator.lastRequest.monthlyIncome());
        assertEquals("装修", generator.lastRequest.purpose());
        assertTrue(generator.lastRequest.ruleCatalog().stream()
                .anyMatch(ref -> "R-DTI".equals(ref.code())));
        assertEquals(1, publisher.events.size());
    }

    @Test
    void 不合规摘要不会落库也不会发事件() {
        generator.result = new GeneratedRiskSummary(
                "申请材料完整，规则 R-DTI 通过，建议批准该笔贷款，后续补充合同资料。",
                List.of("R-DTI"), RiskLevel.LOW, 0.9, "mock");

        assertThrows(DomainException.class, () -> service.generate(applicationId));
        assertTrue(reports.store.isEmpty());
        assertTrue(publisher.events.isEmpty());
    }

    @Test
    void 低置信度直接拒绝且不落库() {
        generator.result = new GeneratedRiskSummary(VALID_SUMMARY, List.of("R-DTI"),
                RiskLevel.MEDIUM, 0.4, "mock");

        assertThrows(AiOutputInvalidException.class, () -> service.generate(applicationId));
        assertTrue(reports.store.isEmpty());
    }

    @Test
    void 引用编造规则不会落库() {
        generator.result = new GeneratedRiskSummary(VALID_SUMMARY, List.of("R-FAKE"),
                RiskLevel.MEDIUM, 0.9, "mock");

        assertThrows(DomainException.class, () -> service.generate(applicationId));
        assertTrue(reports.store.isEmpty());
    }

    @Test
    void 采用摘要后发布采用事件() {
        String reportId = service.generate(applicationId);
        publisher.events.clear();

        service.attach(reportId, "alice");

        assertEquals(RiskSummaryStatus.ATTACHED, reports.find(reportId).orElseThrow().getStatus());
        assertInstanceOf(RiskSummaryAttachedEvent.class, publisher.events.get(0));
    }

    @Test
    void 重复处理被聚合拒绝() {
        String reportId = service.generate(applicationId);
        service.attach(reportId, "alice");

        assertThrows(DomainException.class, () -> service.attach(reportId, "bob"));
    }

    @Test
    void 忽略摘要记录原因且不再可处理() {
        String reportId = service.generate(applicationId);
        service.dismiss(reportId, "alice", "摘要未覆盖真实风险点");

        RiskSummaryReport report = reports.find(reportId).orElseThrow();
        assertEquals(RiskSummaryStatus.DISMISSED, report.getStatus());
        assertEquals("摘要未覆盖真实风险点", report.getRejectReason());
        assertThrows(DomainException.class, () -> service.attach(reportId, "bob"));
    }

    @Test
    void 进件不存在时报错() {
        assertThrows(ResourceNotFoundException.class, () -> service.generate("APP-404"));
    }

    // ---------- 测试替身 ----------

    static class StubGenerator implements RiskSummaryGenerator {
        GeneratedRiskSummary result = new GeneratedRiskSummary(VALID_SUMMARY,
                List.of("R-DTI", "R-AGE"), RiskLevel.MEDIUM, 0.9, "mock");
        RiskSummaryGenerationRequest lastRequest;

        @Override
        public GeneratedRiskSummary generate(RiskSummaryGenerationRequest request) {
            this.lastRequest = request;
            return result;
        }
    }

    static class FakeApplicationRepository implements CreditApplicationRepository {
        private final Map<String, CreditApplication> store = new HashMap<>();

        FakeApplicationRepository(CreditApplication application) {
            store.put(application.getId(), application);
        }

        @Override
        public void save(CreditApplication application) {
            store.put(application.getId(), application);
        }

        @Override
        public Optional<CreditApplication> find(String applicationNo) {
            return Optional.ofNullable(store.get(applicationNo));
        }

        @Override
        public List<CreditApplication> findByCustomer(String customerId) {
            return store.values().stream().filter(a -> a.getCustomerId().equals(customerId)).toList();
        }
    }

    static class FakeReportRepository implements RiskSummaryReportRepository {
        private final Map<String, RiskSummaryReport> store = new HashMap<>();

        @Override
        public void save(RiskSummaryReport report) {
            store.put(report.getId(), report);
        }

        @Override
        public Optional<RiskSummaryReport> find(String id) {
            return Optional.ofNullable(store.get(id));
        }
    }

    static class RecordingPublisher implements DomainEventPublisher {
        private final List<DomainEvent> events = new ArrayList<>();

        @Override
        public void publish(DomainEvent event) {
            events.add(event);
        }
    }
}
