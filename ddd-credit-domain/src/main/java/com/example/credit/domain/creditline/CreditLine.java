package com.example.credit.domain.creditline;

import com.example.credit.domain.shared.AggregateRoot;
import com.example.credit.domain.shared.DomainException;
import com.example.credit.domain.shared.model.Money;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 授信额度聚合根（贷中核心，循环额度）。
 *
 * DDD 要点：
 * 1. 标识=客户号（一客户一授信）；核心不变量：used + frozen <= total；
 * 2. 占用记录 (loanNo, amount) 在聚合内持久——同一借据重复占用幂等；
 * 3. 并发安全双层设计：应用层分布式锁（串行化）+ PO 乐观锁 @Version（兜底防丢失更新）——
 *    这是"锁做优化、约束做正确性"的教科书示范。
 */
@Getter
public class CreditLine extends AggregateRoot<String> {

    private final String customerId;
    private Money totalAmount;
    private Money used;
    private Money frozen;
    private CreditLineStatus status;
    private final List<OccupationRecord> occupations = new ArrayList<>();

    CreditLine(String customerId, Money totalAmount) {
        Objects.requireNonNull(customerId, "客户号不能为空");
        Objects.requireNonNull(totalAmount, "授信总额不能为空");
        this.customerId = customerId;
        this.totalAmount = totalAmount;
        this.used = Money.zero();
        this.frozen = Money.zero();
        this.status = CreditLineStatus.ACTIVE;
    }

    public static CreditLine open(String customerId, Money totalAmount) {
        return new CreditLine(customerId, totalAmount);
    }

    /** 仅供基础设施层重建聚合使用。 */
    public static CreditLine reconstitute(String customerId, Money totalAmount, Money used, Money frozen,
                                          CreditLineStatus status, List<OccupationRecord> occupations) {
        CreditLine line = new CreditLine(customerId, totalAmount);
        line.used = used;
        line.frozen = frozen;
        line.status = status;
        line.occupations.addAll(occupations);
        return line;
    }

    public Money available() {
        return totalAmount.subtract(used).subtract(frozen);
    }

    private Optional<OccupationRecord> occupationOf(String loanNo) {
        return occupations.stream().filter(o -> o.getLoanNo().equals(loanNo)).findFirst();
    }

    /**
     * 占用额度（增量语义）：同一借据多次占用按金额累加（支持还款冲正后的增量恢复）。
     * 提款主流程的幂等由"每次提款生成新借据号"保证；事件重复消费的幂等由消费方去重保证。
     */
    public void occupy(String loanNo, Money amount) {
        if (status != CreditLineStatus.ACTIVE) {
            throw new DomainException("授信[" + customerId + "]当前状态[" + status.getDescription() + "]不可用");
        }
        if (amount.isGreaterThan(available())) {
            throw new InsufficientCreditException(customerId, available().toString(), amount.toString());
        }
        this.used = this.used.add(amount);
        OccupationRecord record = occupationOf(loanNo).orElse(null);
        if (record == null) {
            this.occupations.add(new OccupationRecord(loanNo, amount));
        } else {
            record.increase(amount);
        }
    }

    /** 还款释放额度（按借据+金额精确释放）。 */
    public void release(String loanNo, Money amount) {
        OccupationRecord record = occupationOf(loanNo)
                .orElseThrow(() -> new DomainException("借据[" + loanNo + "]没有额度占用记录，无法释放"));
        if (amount.isGreaterThan(record.getAmount())) {
            throw new DomainException("释放金额超过该借据占用额度");
        }
        record.reduce(amount);
        this.used = this.used.subtract(amount);
        if (record.getAmount().amount().compareTo(java.math.BigDecimal.ZERO) == 0) {
            this.occupations.remove(record);
        }
    }

    /** 调整授信总额（复审调额）。 */
    public void adjustTotal(Money newTotal) {
        if (newTotal.amount().compareTo(this.used.add(this.frozen).amount()) < 0) {
            throw new DomainException("调后总额不能低于已占用+冻结额度");
        }
        this.totalAmount = newTotal;
    }

    public void freeze() {
        if (status != CreditLineStatus.ACTIVE) {
            throw new DomainException("只有生效中的授信可以冻结");
        }
        this.status = CreditLineStatus.FROZEN;
    }

    public void unfreeze() {
        if (status != CreditLineStatus.FROZEN) {
            throw new DomainException("只有冻结状态可以解冻");
        }
        this.status = CreditLineStatus.ACTIVE;
    }

    public void close() {
        if (this.used.amount().signum() != 0) {
            throw new DomainException("存在未结清占用，不能关闭授信");
        }
        this.status = CreditLineStatus.CLOSED;
    }

    @Override
    public String getId() {
        return customerId;
    }
}
