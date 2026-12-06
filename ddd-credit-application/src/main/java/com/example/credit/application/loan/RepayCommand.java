package com.example.credit.application.loan;

import java.math.BigDecimal;

/** 还款命令。 */
public record RepayCommand(BigDecimal amount, String channel, String externalTxnNo) {
}
