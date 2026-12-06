package com.example.credit.infrastructure.persistence.converter;

import com.example.credit.domain.application.CreditApplication;
import com.example.credit.domain.shared.model.Money;
import com.example.credit.infrastructure.persistence.po.CreditApplicationPO;

import java.math.BigDecimal;

/** 授信申请聚合 ↔ PO（纯标量）。 */
public final class CreditApplicationConverter {

    private CreditApplicationConverter() {
    }

    public static CreditApplicationPO toPO(CreditApplication app) {
        CreditApplicationPO po = new CreditApplicationPO();
        po.setApplicationNo(app.getId());
        copyScalars(app, po);
        return po;
    }

    public static void copy(CreditApplication source, CreditApplicationPO target) {
        copyScalars(source, target);
    }

    public static CreditApplication toAggregate(CreditApplicationPO po) {
        return CreditApplication.reconstitute(po.getApplicationNo(), po.getCustomerId(), po.getCustomerName(),
                po.getIdCard(), po.getBirthDate(), Money.of(po.getApplyAmount()), po.getTermMonths(),
                Money.of(po.getMonthlyIncome()), po.getPurpose(), po.getStatus(),
                po.getApprovedAmount() == null ? null : Money.of(po.getApprovedAmount()),
                po.getApprovedAnnualRate(), po.getRejectReason(), po.getSignedContractNo());
    }

    private static void copyScalars(CreditApplication app, CreditApplicationPO po) {
        po.setCustomerId(app.getCustomerId());
        po.setCustomerName(app.getCustomerName());
        po.setIdCard(app.getIdCard());
        po.setBirthDate(app.getBirthDate());
        po.setApplyAmount(app.getApplyAmount().amount());
        po.setTermMonths(app.getTermMonths());
        po.setMonthlyIncome(app.getMonthlyIncome().amount());
        po.setPurpose(app.getPurpose());
        po.setStatus(app.getStatus());
        po.setApprovedAmount(app.getApprovedAmount() == null ? null : app.getApprovedAmount().amount());
        po.setApprovedAnnualRate(app.getApprovedAnnualRate() == null ? BigDecimal.ZERO : app.getApprovedAnnualRate());
        po.setRejectReason(app.getRejectReason());
        po.setSignedContractNo(app.getSignedContractNo());
    }
}
