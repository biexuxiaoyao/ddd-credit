package com.example.credit.domain.risk.summary;

import java.util.Optional;

/** 风险摘要仓储：领域层定义能力，基础设施层决定存储方式（本案例为内存实现）。 */
public interface RiskSummaryReportRepository {

    void save(RiskSummaryReport report);

    Optional<RiskSummaryReport> find(String id);
}
