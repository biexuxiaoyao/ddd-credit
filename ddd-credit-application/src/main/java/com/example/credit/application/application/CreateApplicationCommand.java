package com.example.credit.application.application;

import java.math.BigDecimal;

/** 创建授信申请命令。 */
public record CreateApplicationCommand(String customerId, BigDecimal applyAmount, int termMonths,
                                       BigDecimal monthlyIncome, String purpose) {
}
