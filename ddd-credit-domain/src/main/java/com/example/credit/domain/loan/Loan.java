package com.example.credit.domain.loan;

import com.example.credit.domain.loan.event.InstallmentOverdueEvent;
import com.example.credit.domain.loan.event.LoanDisbursedEvent;
import com.example.credit.domain.loan.event.LoanSettledEvent;
import com.example.credit.domain.repayment.AllocationItem;
import com.example.credit.domain.shared.AggregateRoot;
import com.example.credit.domain.shared.DomainException;
import com.example.credit.domain.shared.model.Money;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * 借据聚合根（贷中核心：发放后的贷款账户）。
 *
 * DDD 要点：
 * 1. 还款计划（期次）是聚合内实体：∑期次本金 == 发放本金 是核心不变量；
 * 2. 还款分摊规则内聚在聚合上（逾期期次优先，期内先息后本）——充血模型；
 * 3. 【逾期是派生状态】：由期次应还日期与实还金额实时推算，不落库存储，
 *    避免"状态与事实不一致"的经典错误；
 * 4. 放款/结清/核销各守卫自己的前置状态。
 */
@Getter
public class Loan extends AggregateRoot<String> {

    private final String loanNo;
    private final String customerId;
    private final String creditLineId;
    private final Money principal;
    private final BigDecimal annualRate;
    private final int termMonths;
    private final RepaymentType repaymentType;
    private LoanStatus status;
    private Instant disbursedAt;
    private String disburseTxnNo;
    private Instant settledAt;
    private boolean writtenOff;
    private final List<Installment> installments = new ArrayList<>();

    Loan(String loanNo, String customerId, String creditLineId, Money principal,
         BigDecimal annualRate, int termMonths, RepaymentType repaymentType) {
        Objects.requireNonNull(loanNo, "借据号不能为空");
        Objects.requireNonNull(principal, "本金不能为空");
        this.loanNo = loanNo;
        this.customerId = customerId;
        this.creditLineId = creditLineId;
        this.principal = principal;
        this.annualRate = annualRate;
        this.termMonths = termMonths;
        this.repaymentType = repaymentType;
        this.status = LoanStatus.DISBURSING;
    }

    /** 仅供基础设施层重建聚合使用。 */
    public static Loan reconstitute(String loanNo, String customerId, String creditLineId, Money principal,
                                    BigDecimal annualRate, int termMonths, RepaymentType repaymentType,
                                    LoanStatus status, Instant disbursedAt, String disburseTxnNo,
                                    Instant settledAt, boolean writtenOff) {
        Loan loan = new Loan(loanNo, customerId, creditLineId, principal, annualRate, termMonths, repaymentType);
        loan.status = status;
        loan.disbursedAt = disbursedAt;
        loan.disburseTxnNo = disburseTxnNo;
        loan.settledAt = settledAt;
        loan.writtenOff = writtenOff;
        return loan;
    }

    /** 仅供基础设施层重建聚合使用。 */
    public void restoreInstallment(Installment installment) {
        this.installments.add(installment);
    }

    /** 放款成功：生成还款计划（由策略计算）→ 状态 DISBURSED。 */
    public void disburse(String txnNo, List<InstallmentPlan> plan, Instant at) {
        if (status != LoanStatus.DISBURSING) {
            throw new DomainException("借据[" + loanNo + "]已处理放款，禁止重复放款（幂等守卫）");
        }
        if (plan == null || plan.size() != termMonths) {
            throw new DomainException("还款计划期数与借据期限不一致");
        }
        Money planPrincipal = plan.stream().map(InstallmentPlan::principal)
                .reduce(Money.zero(), Money::add);
        if (planPrincipal.amount().compareTo(principal.amount()) != 0) {
            throw new DomainException("还款计划本金合计与借据本金不一致（不变量被破坏）");
        }
        this.status = LoanStatus.DISBURSED;
        this.disbursedAt = at;
        this.disburseTxnNo = txnNo;
        for (InstallmentPlan p : plan) {
            this.installments.add(new Installment(p.seqNo(), p.dueDate(), p.principal(), p.interest()));
        }
        registerEvent(new LoanDisbursedEvent(loanNo, customerId, principal, repaymentType, at));
    }

    /**
     * 还款分摊：逾期期次优先（期内先息后本），再按期次顺序处理未到期期次。
     * 返回分配明细（供还款交易记录与冲正），全部结清时发布结清事件。
     */
    public List<AllocationItem> allocate(Money amount, LocalDate asOf) {
        if (status != LoanStatus.DISBURSED) {
            throw new DomainException("借据[" + loanNo + "]状态[" + status.getDescription() + "]不允许还款");
        }
        if (amount.isGreaterThan(totalDue())) {
            throw new DomainException("还款金额超过借据应还总额（多缴请走溢缴款流程）");
        }
        List<AllocationItem> allocations = new ArrayList<>();
        List<Installment> ordered = new ArrayList<>();
        installments.stream().filter(i -> i.isOverdue(asOf)).sorted(Comparator.comparingInt(Installment::getSeqNo))
                .forEach(ordered::add);
        installments.stream().filter(i -> !i.isOverdue(asOf)).sorted(Comparator.comparingInt(Installment::getSeqNo))
                .forEach(ordered::add);
        Money remaining = amount;
        for (Installment installment : ordered) {
            if (remaining.amount().signum() == 0) {
                break;
            }
            // 期内【先息后本】：先抵扣该期利息，再归还本金（信贷行业惯例）
            Money interestPart = remaining.minOf(installment.getInterestDue());
            Money principalPart = remaining.subtract(interestPart).minOf(installment.getPrincipalDue());
            Money usedHere = principalPart.add(interestPart);
            if (usedHere.amount().signum() == 0) {
                continue;
            }
            installment.pay(principalPart, interestPart);
            allocations.add(new AllocationItem(installment.getSeqNo(), principalPart, interestPart));
            remaining = remaining.subtract(usedHere);
        }
        if (installments.stream().allMatch(Installment::fullyPaid)) {
            this.status = LoanStatus.SETTLED;
            this.settledAt = Instant.now();
            registerEvent(new LoanSettledEvent(loanNo, customerId, Instant.now()));
        }
        return allocations;
    }

    /** 冲正：按分配明细逆向恢复期次（用于还款撤销/退款）。 */
    public void restore(List<AllocationItem> allocations) {
        if (status != LoanStatus.DISBURSED && status != LoanStatus.SETTLED) {
            throw new DomainException("借据当前状态不允许冲正");
        }
        for (AllocationItem allocation : allocations) {
            installmentOf(allocation.seqNo()).restore(allocation.principal(), allocation.interest());
        }
        if (status == LoanStatus.SETTLED) {
            this.status = LoanStatus.DISBURSED;
            this.settledAt = null;
        }
    }

    /** 贷后：核销（逾期超过180天且无法收回，经审批后核销——简化为规则直判）。 */
    public void writeOff(LocalDate asOf, int overdueWriteOffDays) {
        if (status != LoanStatus.DISBURSED) {
            throw new DomainException("只有还款中的借据可以核销");
        }
        if (maxOverdueDays(asOf) < overdueWriteOffDays) {
            throw new DomainException("逾期天数未达核销标准(" + overdueWriteOffDays + "天)");
        }
        this.writtenOff = true;
        this.status = LoanStatus.WRITE_OFF;
    }

    public boolean isOverdue(LocalDate asOf) {
        return installments.stream().anyMatch(i -> i.isOverdue(asOf));
    }

    public int maxOverdueDays(LocalDate asOf) {
        return installments.stream().filter(i -> i.isOverdue(asOf))
                .mapToInt(i -> i.overdueDays(asOf)).max().orElse(0);
    }

    public Money totalDue() {
        return installments.stream()
                .map(i -> i.getPrincipalDue().subtract(i.getPrincipalPaid())
                        .add(i.getInterestDue().subtract(i.getInterestPaid())))
                .reduce(Money.zero(), Money::add);
    }

    public Money remainingPrincipal() {
        return installments.stream()
                .map(i -> i.getPrincipalDue().subtract(i.getPrincipalPaid()))
                .reduce(Money.zero(), Money::add);
    }

    public Money overdueAmount(LocalDate asOf) {
        return installments.stream().filter(i -> i.isOverdue(asOf))
                .map(Installment::unpaidAmount)
                .reduce(Money.zero(), Money::add);
    }

    public List<Installment> overdueInstallments(LocalDate asOf) {
        return installments.stream().filter(i -> i.isOverdue(asOf))
                .sorted(Comparator.comparingInt(Installment::getSeqNo)).toList();
    }

    private Installment installmentOf(int seqNo) {
        return installments.stream().filter(i -> i.getSeqNo() == seqNo).findFirst()
                .orElseThrow(() -> new DomainException("期次不存在: " + seqNo));
    }

    @Override
    public String getId() {
        return loanNo;
    }
}
