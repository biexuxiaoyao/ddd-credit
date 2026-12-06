package com.example.credit.domain.risk;

/**
 * 征信机构端口（防腐层接口声明在领域层）。
 * 真实实现对接人行征信/百行征信 SDK；接口调用昂贵且受限流配额——
 * 基础设施适配器内嵌【限流 + 熔断】保护（见 MockCreditBureauAdapter）。
 */
public interface CreditBureauPort {

    CreditReport query(String idCard);

    record CreditReport(String idCard, int score, boolean overdueRecord) {
    }
}
