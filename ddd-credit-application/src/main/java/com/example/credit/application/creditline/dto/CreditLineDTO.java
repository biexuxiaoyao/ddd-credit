package com.example.credit.application.creditline.dto;

import com.example.credit.domain.creditline.CreditLine;

/** 授信额度查询结果。 */
public record CreditLineDTO(String customerId, String status, String statusDesc,
                            String totalAmount, String used, String frozen, String available) {

    public static CreditLineDTO from(CreditLine line) {
        return new CreditLineDTO(line.getId(), line.getStatus().name(), line.getStatus().getDescription(),
                line.getTotalAmount().toString(), line.getUsed().toString(),
                line.getFrozen().toString(), line.available().toString());
    }
}
