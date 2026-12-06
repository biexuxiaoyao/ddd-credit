package com.example.credit.application.repayment.dto;

import com.example.credit.domain.repayment.RepaymentTransaction;

import java.time.Instant;
import java.util.List;

/** 还款交易查询结果。 */
public record RepaymentDTO(String repayNo, String loanNo, String amount, String channel,
                           String externalTxnNo, String status, String payTxnNo,
                           Instant successAt, Instant reversedAt, List<AllocationDTO> allocations) {

    public record AllocationDTO(int seqNo, String principal, String interest) {
    }

    public static RepaymentDTO from(RepaymentTransaction txn) {
        return new RepaymentDTO(txn.getId(), txn.getLoanNo(), txn.getAmount().toString(), txn.getChannel(),
                txn.getExternalTxnNo(), txn.getStatus().name(), txn.getPayTxnNo(),
                txn.getSuccessAt(), txn.getReversedAt(),
                txn.getAllocations().stream()
                        .map(a -> new AllocationDTO(a.seqNo(), a.principal().toString(), a.interest().toString()))
                        .toList());
    }
}
