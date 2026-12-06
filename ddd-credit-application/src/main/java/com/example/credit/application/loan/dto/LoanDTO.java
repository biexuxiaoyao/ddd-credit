package com.example.credit.application.loan.dto;

import com.example.credit.domain.loan.Loan;

import java.time.LocalDate;
import java.util.List;

/** 借据查询结果。 */
public record LoanDTO(String loanNo, String customerId, String principal, String annualRate,
                      int termMonths, String repaymentType, String status, String statusDesc,
                      boolean overdue, int maxOverdueDays, String remainingPrincipal, List<InstallmentDTO> installments) {

    public static LoanDTO from(Loan loan, LocalDate asOf) {
        List<InstallmentDTO> installments = loan.getInstallments().stream().map(InstallmentDTO::from).toList();
        return new LoanDTO(loan.getId(), loan.getCustomerId(), loan.getPrincipal().toString(),
                loan.getAnnualRate().toString(), loan.getTermMonths(), loan.getRepaymentType().getDescription(),
                loan.getStatus().name(), loan.getStatus().getDescription(),
                loan.isOverdue(asOf), loan.maxOverdueDays(asOf), loan.remainingPrincipal().toString(),
                installments);
    }
}
