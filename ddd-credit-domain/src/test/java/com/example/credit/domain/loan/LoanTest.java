package com.example.credit.domain.loan;

import com.example.credit.domain.loan.strategy.AnnuityStrategy;
import com.example.credit.domain.repayment.AllocationItem;
import com.example.credit.domain.shared.model.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 借据聚合测试：放款幂等、还款分摊顺序、冲正、结清、核销。 */
class LoanTest {

    private final AnnuityStrategy strategy = new AnnuityStrategy();

    private Loan disbursedLoan() {
        Loan loan = new Loan("LN-1", "CU001", "CU001", Money.ofYuan("120000"),
                new BigDecimal("0.072"), 12, RepaymentType.ANNUITY);
        List<InstallmentPlan> plan = strategy.generatePlan(loan.getPrincipal(), loan.getAnnualRate(),
                12, LocalDate.of(2026, 1, 20));
        loan.disburse("PAY-TXN", plan, Instant.now());
        loan.pullDomainEvents();
        return loan;
    }

    @Test
    void 放款生成计划且不可重复放款() {
        Loan loan = disbursedLoan();
        assertEquals(LoanStatus.DISBURSED, loan.getStatus());
        assertEquals(12, loan.getInstallments().size());
        assertThrows(com.example.credit.domain.shared.DomainException.class,
                () -> loan.disburse("PAY-TXN2", strategy.generatePlan(loan.getPrincipal(),
                        loan.getAnnualRate(), 12, LocalDate.now()), Instant.now()));
    }

    @Test
    void 还款分摊_先还逾期期次() {
        Loan loan = disbursedLoan();
        // 模拟第一期已逾期（应还日 2026-01-20，当前 2026-02-25）
        LocalDate asOf = LocalDate.of(2026, 2, 25);
        assertTrue(loan.isOverdue(asOf));
        Money firstDue = loan.getInstallments().get(0).unpaidAmount();
        List<AllocationItem> allocations = loan.allocate(firstDue, asOf);
        assertEquals(1, allocations.size());
        assertEquals(1, allocations.get(0).seqNo());
    }

    @Test
    void 还款超额被拒绝() {
        Loan loan = disbursedLoan();
        assertThrows(com.example.credit.domain.shared.DomainException.class,
                () -> loan.allocate(Money.ofYuan("999999"), LocalDate.now()));
    }

    @Test
    void 全部结清后借据状态流转() {
        Loan loan = disbursedLoan();
        LocalDate asOf = LocalDate.now().plusMonths(13);
        Money totalDue = loan.totalDue();
        loan.allocate(totalDue, asOf);
        assertEquals(LoanStatus.SETTLED, loan.getStatus());
        assertEquals(Money.zero(), loan.remainingPrincipal());
    }

    @Test
    void 冲正恢复期次与状态() {
        Loan loan = disbursedLoan();
        LocalDate asOf = LocalDate.now().plusMonths(13);
        Money totalDue = loan.totalDue();
        List<AllocationItem> allocations = loan.allocate(totalDue, asOf);
        assertEquals(LoanStatus.SETTLED, loan.getStatus());
        loan.restore(allocations);
        assertEquals(LoanStatus.DISBURSED, loan.getStatus());
        assertEquals(totalDue, loan.totalDue());
    }

    @Test
    void 逾期天数与核销门槛() {
        Loan loan = disbursedLoan();
        LocalDate asOf = LocalDate.of(2026, 1, 20).plusDays(200);
        assertTrue(loan.isOverdue(asOf));
        assertEquals(200, loan.maxOverdueDays(asOf));
        loan.writeOff(asOf, 180);
        assertEquals(LoanStatus.WRITE_OFF, loan.getStatus());
        assertFalse(loan.getInstallments().isEmpty());
    }
}
