package com.example.credit.infrastructure.persistence.converter;

import com.example.credit.domain.creditline.CreditLine;
import com.example.credit.domain.creditline.OccupationRecord;
import com.example.credit.domain.shared.model.Money;
import com.example.credit.infrastructure.persistence.po.CreditLinePO;
import com.example.credit.infrastructure.persistence.po.CreditOccupationPO;

import java.util.ArrayList;

/** 额度聚合 ↔ PO（占用明细可变 → 全量同步；version 由 JPA 管理，不触碰）。 */
public final class CreditLineConverter {

    private CreditLineConverter() {
    }

    public static CreditLinePO toPO(CreditLine line) {
        CreditLinePO po = new CreditLinePO();
        po.setCustomerId(line.getId());
        copyScalars(line, po);
        po.setOccupations(new ArrayList<>(line.getOccupations().stream()
                .map(o -> toOccupationPO(o, po)).toList()));
        return po;
    }

    public static void copy(CreditLine source, CreditLinePO target) {
        copyScalars(source, target);
        target.getOccupations().clear();
        target.getOccupations().addAll(source.getOccupations().stream()
                .map(o -> toOccupationPO(o, target)).toList());
    }

    public static CreditLine toAggregate(CreditLinePO po) {
        var occupations = po.getOccupations().stream()
                .map(o -> OccupationRecord.reconstitute(o.getLoanNo(), Money.of(o.getAmount())))
                .toList();
        return CreditLine.reconstitute(po.getCustomerId(), Money.of(po.getTotalAmount()),
                Money.of(po.getUsed()), Money.of(po.getFrozen()), po.getStatus(), occupations);
    }

    private static void copyScalars(CreditLine line, CreditLinePO po) {
        po.setTotalAmount(line.getTotalAmount().amount());
        po.setUsed(line.getUsed().amount());
        po.setFrozen(line.getFrozen().amount());
        po.setStatus(line.getStatus());
    }

    private static CreditOccupationPO toOccupationPO(OccupationRecord record, CreditLinePO po) {
        CreditOccupationPO occupationPO = new CreditOccupationPO();
        occupationPO.setLoanNo(record.getLoanNo());
        occupationPO.setAmount(record.getAmount().amount());
        occupationPO.setCreditLine(po);
        return occupationPO;
    }
}
