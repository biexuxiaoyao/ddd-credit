package com.example.credit.domain.repayment;

import java.util.concurrent.atomic.AtomicLong;

/** 还款交易工厂。 */
public class RepaymentFactory {

    private static final AtomicLong SEQ = new AtomicLong();

    public RepaymentTransaction create(String loanNo, com.example.credit.domain.shared.model.Money amount,
                                       String channel, String externalTxnNo) {
        return new RepaymentTransaction("RP-" + SEQ.incrementAndGet(), loanNo, amount, channel, externalTxnNo);
    }
}
