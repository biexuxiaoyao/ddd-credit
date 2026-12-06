package com.example.credit.domain.repayment;

import com.example.credit.domain.shared.model.Money;

/**
 * 支付渠道端口（放款/代扣）——防腐层接口。
 * 真实实现对接第三方支付/银行代扣；适配器内嵌限流+熔断（见 MockPaymentGateway）。
 */
public interface PaymentChannelGateway {

    /** 放款（出金）。 */
    GatewayResult disburse(String loanNo, Money amount, String channel);

    /** 代扣（入金）。 */
    GatewayResult collect(String repayNo, Money amount, String channel);

    record GatewayResult(boolean success, String externalTxnNo, String message) {
    }
}
