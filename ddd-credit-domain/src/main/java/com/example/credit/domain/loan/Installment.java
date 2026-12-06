package com.example.credit.domain.loan;

import com.example.credit.domain.shared.Entity;
import com.example.credit.domain.shared.DomainException;
import com.example.credit.domain.shared.model.Money;
import lombok.Getter;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * 还款期次（借据聚合内实体，局部标识=期次号）。
 * 金额口径：Due=应还，Paid=已还；不变量：Paid <= Due（分项守卫）。
 */
@Getter
public class Installment extends Entity<Integer> {

    private final int seqNo;
    private final LocalDate dueDate;
    private final Money principalDue;
    private final Money interestDue;
    private Money principalPaid;
    private Money interestPaid;
    private InstallmentStatus status;

    Installment(int seqNo, LocalDate dueDate, Money principalDue, Money interestDue) {
        Objects.requireNonNull(dueDate, "应还日期不能为空");
        this.seqNo = seqNo;
        this.dueDate = dueDate;
        this.principalDue = principalDue;
        this.interestDue = interestDue;
        this.principalPaid = Money.zero();
        this.interestPaid = Money.zero();
        this.status = InstallmentStatus.UNPAID;
    }

    /** 仅供基础设施层重建聚合使用。 */
    public static Installment reconstitute(int seqNo, LocalDate dueDate, Money principalDue, Money interestDue,
                                           Money principalPaid, Money interestPaid, InstallmentStatus status) {
        Installment installment = new Installment(seqNo, dueDate, principalDue, interestDue);
        installment.principalPaid = principalPaid;
        installment.interestPaid = interestPaid;
        installment.status = status;
        return installment;
    }

    boolean isOverdue(LocalDate asOf) {
        return !fullyPaid() && dueDate.isBefore(asOf);
    }

    int overdueDays(LocalDate asOf) {
        if (!isOverdue(asOf)) {
            return 0;
        }
        return (int) ChronoUnit.DAYS.between(dueDate, asOf);
    }

    Money unpaidAmount() {
        return principalDue.subtract(principalPaid).add(interestDue.subtract(interestPaid));
    }

    boolean fullyPaid() {
        return status == InstallmentStatus.PAID;
    }

    void pay(Money principal, Money interest) {
        Money newPrincipalPaid = principalPaid.add(principal);
        Money newInterestPaid = interestPaid.add(interest);
        if (newPrincipalPaid.isGreaterThan(principalDue) || newInterestPaid.isGreaterThan(interestDue)) {
            throw new DomainException("期次[" + seqNo + "]分项还款超额");
        }
        this.principalPaid = newPrincipalPaid;
        this.interestPaid = newInterestPaid;
        refreshStatus();
    }

    void restore(Money principal, Money interest) {
        this.principalPaid = principalPaid.subtract(principal);
        this.interestPaid = interestPaid.subtract(interest);
        refreshStatus();
    }

    private void refreshStatus() {
        boolean principalDone = principalPaid.amount().compareTo(principalDue.amount()) == 0;
        boolean interestDone = interestPaid.amount().compareTo(interestDue.amount()) == 0;
        if (principalDone && interestDone) {
            this.status = InstallmentStatus.PAID;
        } else if (principalPaid.amount().signum() > 0 || interestPaid.amount().signum() > 0) {
            this.status = InstallmentStatus.PARTIAL;
        } else {
            this.status = InstallmentStatus.UNPAID;
        }
    }

    @Override
    public Integer getId() {
        return seqNo;
    }
}
