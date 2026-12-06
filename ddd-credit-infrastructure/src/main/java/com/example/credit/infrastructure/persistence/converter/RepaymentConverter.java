package com.example.credit.infrastructure.persistence.converter;

import com.example.credit.domain.repayment.AllocationItem;
import com.example.credit.domain.repayment.RepaymentTransaction;
import com.example.credit.domain.shared.model.Money;
import com.example.credit.infrastructure.persistence.po.AllocationPO;
import com.example.credit.infrastructure.persistence.po.RepaymentPO;

import java.util.ArrayList;

/** 还款交易聚合 ↔ PO（分配明细在确认时写入 → 全量同步）。 */
public final class RepaymentConverter {

    private RepaymentConverter() {
    }

    public static RepaymentPO toPO(RepaymentTransaction txn) {
        RepaymentPO po = new RepaymentPO();
        po.setRepayNo(txn.getId());
        copyScalars(txn, po);
        po.setAllocations(new ArrayList<>(txn.getAllocations().stream()
                .map(a -> toAllocationPO(a, po)).toList()));
        return po;
    }

    public static void copy(RepaymentTransaction source, RepaymentPO target) {
        copyScalars(source, target);
        target.getAllocations().clear();
        target.getAllocations().addAll(source.getAllocations().stream()
                .map(a -> toAllocationPO(a, target)).toList());
    }

    public static RepaymentTransaction toAggregate(RepaymentPO po) {
        RepaymentTransaction txn = RepaymentTransaction.reconstitute(po.getRepayNo(), po.getLoanNo(),
                Money.of(po.getAmount()), po.getChannel(), po.getExternalTxnNo(), po.getStatus(),
                po.getPayTxnNo(), po.getSuccessAt(), po.getReversedAt());
        po.getAllocations().forEach(a -> txn.restoreAllocation(
                new AllocationItem(a.getSeqNo(), Money.of(a.getPrincipal()), Money.of(a.getInterest()))));
        return txn;
    }

    private static void copyScalars(RepaymentTransaction txn, RepaymentPO po) {
        po.setLoanNo(txn.getLoanNo());
        po.setAmount(txn.getAmount().amount());
        po.setChannel(txn.getChannel());
        po.setExternalTxnNo(txn.getExternalTxnNo());
        po.setStatus(txn.getStatus());
        po.setPayTxnNo(txn.getPayTxnNo());
        po.setSuccessAt(txn.getSuccessAt());
        po.setReversedAt(txn.getReversedAt());
    }

    private static AllocationPO toAllocationPO(AllocationItem item, RepaymentPO po) {
        AllocationPO allocationPO = new AllocationPO();
        allocationPO.setSeqNo(item.seqNo());
        allocationPO.setPrincipal(item.principal().amount());
        allocationPO.setInterest(item.interest().amount());
        allocationPO.setRepayment(po);
        return allocationPO;
    }
}
