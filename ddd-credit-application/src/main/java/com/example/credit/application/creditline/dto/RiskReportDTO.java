package com.example.credit.application.creditline.dto;

import com.example.credit.domain.risk.RiskReport;

import java.util.List;

/** 风控报告查询结果。 */
public record RiskReportDTO(String applicationNo, String decision, List<String> passedRules,
                            List<String> failedRules) {

    public static RiskReportDTO from(RiskReport report) {
        return new RiskReportDTO(report.applicationNo(), report.decision().name(),
                report.passedRules(), report.failedRules());
    }
}
