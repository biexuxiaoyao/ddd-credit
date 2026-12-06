package com.example.credit.domain.creditline;

import com.example.credit.domain.shared.Entity;
import com.example.credit.domain.shared.model.Money;
import lombok.Getter;

/**
 * 额度占用记录（聚合内实体，局部标识=借据号）。
 * 幂等的来源：同一借据重复占用直接返回；释放按借据+金额精确扣减。
 */
@Getter
public class OccupationRecord extends Entity<String> {

    private final String loanNo;
    private Money amount;

    OccupationRecord(String loanNo, Money amount) {
        this.loanNo = loanNo;
        this.amount = amount;
    }

    /** 仅供基础设施层重建聚合使用。 */
    public static OccupationRecord reconstitute(String loanNo, Money amount) {
        return new OccupationRecord(loanNo, amount);
    }

    void reduce(Money amount) {
        this.amount = this.amount.subtract(amount);
    }

    void increase(Money amount) {
        this.amount = this.amount.add(amount);
    }

    @Override
    public String getId() {
        return loanNo;
    }
}
