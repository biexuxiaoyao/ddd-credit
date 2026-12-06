package com.example.credit.application.loan.dto;

import com.example.credit.domain.loan.Installment;

import java.time.LocalDate;

/** 期次查询结果。 */
public record InstallmentDTO(int seqNo, LocalDate dueDate, String principalDue, String interestDue,
                             String principalPaid, String interestPaid, String status) {

    public static InstallmentDTO from(Installment installment) {
        return new InstallmentDTO(installment.getSeqNo(), installment.getDueDate(),
                installment.getPrincipalDue().toString(), installment.getInterestDue().toString(),
                installment.getPrincipalPaid().toString(), installment.getInterestPaid().toString(),
                installment.getStatus().name());
    }
}
