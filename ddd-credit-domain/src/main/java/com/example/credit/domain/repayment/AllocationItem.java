package com.example.credit.domain.repayment;

import com.example.credit.domain.shared.model.Money;

/**
 * 还款分配明细（一笔还款如何分摊到各期次）。
 * 冲正时按此明细逆向恢复——分配记录是资金安全的关键凭据。
 */
public record AllocationItem(int seqNo, Money principal, Money interest) {

    public Money total() {
        return principal.add(interest);
    }
}
