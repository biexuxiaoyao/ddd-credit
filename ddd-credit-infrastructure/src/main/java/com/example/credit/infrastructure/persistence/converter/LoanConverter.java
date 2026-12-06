package com.example.credit.infrastructure.persistence.converter;

import com.example.credit.domain.loan.Installment;
import com.example.credit.domain.loan.Loan;
import com.example.credit.domain.shared.model.Money;
import com.example.credit.infrastructure.persistence.po.InstallmentPO;
import com.example.credit.infrastructure.persistence.po.LoanPO;

import java.util.ArrayList;

/** 借据聚合 ↔ PO（期次可变 → 全量同步）。 */
public final class LoanConverter {

    private LoanConverter() {
    }

    public static LoanPO toPO(Loan loan) {
        LoanPO po = new LoanPO();
        po.setLoanNo(loan.getId());
        copyScalars(loan, po);
        po.setInstallments(new ArrayList<>(loan.getInstallments().stream()
                .map(i -> toInstallmentPO(i, po)).toList()));
        return po;
    }

    public static void copy(Loan source, LoanPO target) {
        copyScalars(source, target);
        target.getInstallments().clear();
        target.getInstallments().addAll(source.getInstallments().stream()
                .map(i -> toInstallmentPO(i, target)).toList());
    }

    public static Loan toAggregate(LoanPO po) {
        Loan loan = Loan.reconstitute(po.getLoanNo(), po.getCustomerId(), po.getCreditLineId(),
                Money.of(po.getPrincipal()), po.getAnnualRate(), po.getTermMonths(), po.getRepaymentType(),
                po.getStatus(), po.getDisbursedAt(), po.getDisburseTxnNo(), po.getSettledAt(), po.isWrittenOff());
        for (InstallmentPO i : po.getInstallments()) {
            loan.restoreInstallment(Installment.reconstitute(i.getSeqNo(), i.getDueDate(),
                    Money.of(i.getPrincipalDue()), Money.of(i.getInterestDue()),
                    Money.of(i.getPrincipalPaid()), Money.of(i.getInterestPaid()), i.getStatus()));
        }
        return loan;
    }

    private static void copyScalars(Loan loan, LoanPO po) {
        po.setCustomerId(loan.getCustomerId());
        po.setCreditLineId(loan.getCreditLineId());
        po.setPrincipal(loan.getPrincipal().amount());
        po.setAnnualRate(loan.getAnnualRate());
        po.setTermMonths(loan.getTermMonths());
        po.setRepaymentType(loan.getRepaymentType());
        po.setStatus(loan.getStatus());
        po.setDisbursedAt(loan.getDisbursedAt());
        po.setDisburseTxnNo(loan.getDisburseTxnNo());
        po.setSettledAt(loan.getSettledAt());
        po.setWrittenOff(loan.isWrittenOff());
    }

    private static InstallmentPO toInstallmentPO(Installment installment, LoanPO po) {
        InstallmentPO installmentPO = new InstallmentPO();
        installmentPO.setSeqNo(installment.getSeqNo());
        installmentPO.setDueDate(installment.getDueDate());
        installmentPO.setPrincipalDue(installment.getPrincipalDue().amount());
        installmentPO.setInterestDue(installment.getInterestDue().amount());
        installmentPO.setPrincipalPaid(installment.getPrincipalPaid().amount());
        installmentPO.setInterestPaid(installment.getInterestPaid().amount());
        installmentPO.setStatus(installment.getStatus());
        installmentPO.setLoan(po);
        return installmentPO;
    }
}
