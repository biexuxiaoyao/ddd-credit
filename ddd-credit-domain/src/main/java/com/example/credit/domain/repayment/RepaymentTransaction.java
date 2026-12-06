package com.example.credit.domain.repayment;

import com.example.credit.domain.shared.AggregateRoot;
import com.example.credit.domain.shared.DomainException;
import com.example.credit.domain.shared.model.Money;
import lombok.Getter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 还款交易聚合根。
 *
 * DDD 要点：
 * 1. externalTxnNo（外部支付流水号）是幂等键：同一笔渠道回调只处理一次；
 * 2. 分配明细随交易持久化——冲正的依据，防止"撤销了交易但忘了恢复期次"的资金事故；
 * 3. 状态机：PROCESSING → SUCCEEDED → REVERSED。
 */
@Getter
public class RepaymentTransaction extends AggregateRoot<String> {

    private final String repayNo;
    private final String loanNo;
    private final Money amount;
    private final String channel;
    private final String externalTxnNo;
    private RepaymentStatus status;
    private String payTxnNo;
    private Instant successAt;
    private Instant reversedAt;
    private final List<AllocationItem> allocations = new ArrayList<>();

    RepaymentTransaction(String repayNo, String loanNo, Money amount, String channel, String externalTxnNo) {
        Objects.requireNonNull(repayNo, "还款流水号不能为空");
        Objects.requireNonNull(loanNo, "借据号不能为空");
        Objects.requireNonNull(externalTxnNo, "外部流水号不能为空（幂等键）");
        this.repayNo = repayNo;
        this.loanNo = loanNo;
        this.amount = amount;
        this.channel = channel;
        this.externalTxnNo = externalTxnNo;
        this.status = RepaymentStatus.PROCESSING;
    }

    /** 仅供基础设施层重建聚合使用。 */
    public static RepaymentTransaction reconstitute(String repayNo, String loanNo, Money amount, String channel,
                                                    String externalTxnNo, RepaymentStatus status, String payTxnNo,
                                                    Instant successAt, Instant reversedAt) {
        RepaymentTransaction txn = new RepaymentTransaction(repayNo, loanNo, amount, channel, externalTxnNo);
        txn.status = status;
        txn.payTxnNo = payTxnNo;
        txn.successAt = successAt;
        txn.reversedAt = reversedAt;
        return txn;
    }

    public void confirmSuccess(String payTxnNo, List<AllocationItem> allocations) {
        if (status != RepaymentStatus.PROCESSING) {
            throw new DomainException("还款交易[" + repayNo + "]状态[" + status.getDescription() + "]不允许确认成功");
        }
        this.status = RepaymentStatus.SUCCEEDED;
        this.payTxnNo = payTxnNo;
        this.allocations.addAll(allocations);
        this.successAt = Instant.now();
    }

    public void reverse() {
        if (status != RepaymentStatus.SUCCEEDED) {
            throw new DomainException("只有成功的还款交易可以冲正");
        }
        this.status = RepaymentStatus.REVERSED;
        this.reversedAt = Instant.now();
    }

    /** 仅供基础设施层重建聚合使用。 */
    public void restoreAllocation(AllocationItem allocation) {
        this.allocations.add(allocation);
    }

    /** 占用本金（供额度恢复/重新占用计算）。 */
    public Money allocatedPrincipal() {
        return allocations.stream().map(AllocationItem::principal).reduce(Money.zero(), Money::add);
    }

    @Override
    public String getId() {
        return repayNo;
    }
}
