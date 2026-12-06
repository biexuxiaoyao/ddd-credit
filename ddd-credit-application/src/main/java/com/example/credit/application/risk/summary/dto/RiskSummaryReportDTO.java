package com.example.credit.application.risk.summary.dto;

import com.example.credit.domain.risk.summary.RiskSummaryReport;

import java.time.Instant;
import java.util.List;

/** 风险摘要查询结果（审批工作台）。 */
public record RiskSummaryReportDTO(String reportId, String applicationId, String summary,
                                   List<String> ruleCodes, String suggestedRiskLevel,
                                   String suggestedRiskLevelDesc, double confidence,
                                   String status, String statusDesc, String model,
                                   String reviewer, String rejectReason, Instant createdAt) {

    public static RiskSummaryReportDTO from(RiskSummaryReport report) {
        return new RiskSummaryReportDTO(
                report.getId(),
                report.getApplicationId(),
                report.getSummary(),
                report.getRuleCodes(),
                report.getSuggestedRiskLevel().name(),
                report.getSuggestedRiskLevel().getDescription(),
                report.getConfidence(),
                report.getStatus().name(),
                report.getStatus().getDescription(),
                report.getModel(),
                report.getReviewer(),
                report.getRejectReason(),
                report.getCreatedAt());
    }
}
