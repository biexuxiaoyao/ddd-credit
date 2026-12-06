package com.example.credit.application.application.dto;

import com.example.credit.domain.application.CreditApplication;

import java.math.BigDecimal;

/** 授信申请查询结果。 */
public record ApplicationDTO(String applicationNo, String customerId, String customerName,
                             String applyAmount, int termMonths, String monthlyIncome, String purpose,
                             String status, String statusDesc, String approvedAmount,
                             BigDecimal approvedAnnualRate, String rejectReason, String signedContractNo) {

    public static ApplicationDTO from(CreditApplication app) {
        return new ApplicationDTO(app.getId(), app.getCustomerId(), app.getCustomerName(),
                app.getApplyAmount().toString(), app.getTermMonths(),
                app.getMonthlyIncome() == null ? null : app.getMonthlyIncome().toString(),
                app.getPurpose(), app.getStatus().name(), app.getStatus().getDescription(),
                app.getApprovedAmount() == null ? null : app.getApprovedAmount().toString(),
                app.getApprovedAnnualRate(), app.getRejectReason(), app.getSignedContractNo());
    }
}
