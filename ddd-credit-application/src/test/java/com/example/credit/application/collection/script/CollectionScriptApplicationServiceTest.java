package com.example.credit.application.collection.script;

import com.example.credit.application.ai.AiOutputInvalidException;
import com.example.credit.domain.collection.script.CollectionScriptDraft;
import com.example.credit.domain.collection.script.CollectionScriptDraftRepository;
import com.example.credit.domain.collection.script.CollectionScriptPolicy;
import com.example.credit.domain.collection.script.CollectionScriptStatus;
import com.example.credit.domain.collection.script.CollectionStage;
import com.example.credit.domain.collection.script.event.CollectionScriptApprovedEvent;
import com.example.credit.domain.loan.Loan;
import com.example.credit.domain.loan.LoanFactory;
import com.example.credit.domain.loan.LoanRepository;
import com.example.credit.domain.loan.LoanStatus;
import com.example.credit.domain.loan.RepaymentType;
import com.example.credit.domain.shared.DomainException;
import com.example.credit.domain.shared.ResourceNotFoundException;
import com.example.credit.domain.shared.event.DomainEvent;
import com.example.credit.domain.shared.event.DomainEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 应用服务编排：AI → 合规 → 聚合 → 落库 → 事件，违规话术绝不落库。 */
class CollectionScriptApplicationServiceTest {

    private static final String VALID_SCRIPT =
            "您好，这里是XX消费金融客服中心，请尽快通过官方渠道完成本期还款，如有困难请联系客服协商。";

    private FakeLoanRepository loans;
    private FakeDraftRepository drafts;
    private RecordingPublisher publisher;
    private StubGenerator generator;
    private CollectionScriptApplicationService service;
    private String loanId;

    @BeforeEach
    void setUp() {
        Loan loan = new LoanFactory().create("C-1", "CL-1", new BigDecimal("50000"),
                new BigDecimal("0.12"), 12, RepaymentType.ANNUITY);
        loans = new FakeLoanRepository(loan);
        drafts = new FakeDraftRepository();
        publisher = new RecordingPublisher();
        generator = new StubGenerator();
        service = new CollectionScriptApplicationService(loans, drafts, generator,
                new CollectionScriptPolicy(), publisher);
        loanId = loan.getId();
    }

    @Test
    void 生成话术时携带借据上下文并落库发事件() {
        String draftId = service.generate(loanId, CollectionStage.M1);

        CollectionScriptDraft draft = drafts.find(draftId).orElseThrow();
        assertEquals(CollectionScriptStatus.DRAFT, draft.getStatus());
        assertEquals(loanId, draft.getLoanId());
        assertEquals(CollectionStage.M1, draft.getStage());
        assertEquals(loanId, generator.lastRequest.loanId());
        assertEquals("50000.00", generator.lastRequest.principal());
        assertEquals(0, generator.lastRequest.overdueDays());
        assertEquals(1, publisher.events.size());
    }

    @Test
    void 违规话术不会落库也不会发事件() {
        generator.result = new GeneratedCollectionScript(
                "您好，这里是XX消费金融客服中心，请尽快还款，否则我们将爆通讯录并联系你家人。",
                "mock", 0.9);

        assertThrows(DomainException.class, () -> service.generate(loanId, CollectionStage.M2));
        assertTrue(drafts.store.isEmpty());
        assertTrue(publisher.events.isEmpty());
    }

    @Test
    void 低置信度直接拒绝且不落库() {
        generator.result = new GeneratedCollectionScript(VALID_SCRIPT, "mock", 0.3);

        assertThrows(AiOutputInvalidException.class, () -> service.generate(loanId, CollectionStage.M1));
        assertTrue(drafts.store.isEmpty());
    }

    @Test
    void 审批通过后发布通过事件() {
        String draftId = service.generate(loanId, CollectionStage.M1);
        publisher.events.clear();

        service.approve(draftId, "alice");

        assertEquals(CollectionScriptStatus.APPROVED, drafts.find(draftId).orElseThrow().getStatus());
        assertInstanceOf(CollectionScriptApprovedEvent.class, publisher.events.get(0));
    }

    @Test
    void 重复审批被聚合拒绝() {
        String draftId = service.generate(loanId, CollectionStage.M1);
        service.approve(draftId, "alice");

        assertThrows(DomainException.class, () -> service.approve(draftId, "bob"));
    }

    @Test
    void 驳回记录原因且不再可审批() {
        String draftId = service.generate(loanId, CollectionStage.M1);
        service.reject(draftId, "alice", "话术语气过强");

        CollectionScriptDraft draft = drafts.find(draftId).orElseThrow();
        assertEquals(CollectionScriptStatus.REJECTED, draft.getStatus());
        assertEquals("话术语气过强", draft.getRejectReason());
        assertThrows(DomainException.class, () -> service.approve(draftId, "bob"));
    }

    @Test
    void 借据不存在时报错() {
        assertThrows(ResourceNotFoundException.class,
                () -> service.generate("LN-404", CollectionStage.M1));
    }

    @Test
    void 催收阶段为空时报错() {
        assertThrows(DomainException.class, () -> service.generate(loanId, null));
    }

    // ---------- 测试替身 ----------

    static class StubGenerator implements CollectionScriptGenerator {
        GeneratedCollectionScript result = new GeneratedCollectionScript(VALID_SCRIPT,
                "mock-deterministic", 0.9);
        CollectionScriptGenerationRequest lastRequest;

        @Override
        public GeneratedCollectionScript generate(CollectionScriptGenerationRequest request) {
            this.lastRequest = request;
            return result;
        }
    }

    static class FakeLoanRepository implements LoanRepository {
        private final Map<String, Loan> store = new HashMap<>();

        FakeLoanRepository(Loan loan) {
            store.put(loan.getId(), loan);
        }

        @Override
        public void save(Loan loan) {
            store.put(loan.getId(), loan);
        }

        @Override
        public Optional<Loan> find(String loanNo) {
            return Optional.ofNullable(store.get(loanNo));
        }

        @Override
        public List<Loan> findByStatus(LoanStatus status) {
            return store.values().stream().filter(l -> l.getStatus() == status).toList();
        }

        @Override
        public List<Loan> findByCustomer(String customerId) {
            return store.values().stream().filter(l -> l.getCustomerId().equals(customerId)).toList();
        }
    }

    static class FakeDraftRepository implements CollectionScriptDraftRepository {
        private final Map<String, CollectionScriptDraft> store = new HashMap<>();

        @Override
        public void save(CollectionScriptDraft draft) {
            store.put(draft.getId(), draft);
        }

        @Override
        public Optional<CollectionScriptDraft> find(String id) {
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
