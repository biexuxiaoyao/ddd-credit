package com.example.credit.infrastructure.ai;

import com.example.credit.domain.risk.summary.RiskSummaryReport;
import com.example.credit.domain.risk.summary.RiskSummaryReportRepository;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 内存版风险摘要仓储（教学演示用）。
 *
 * 生产替换为 JPA 实现即可，领域层与用例代码不需要改——这就是仓储接口的价值。
 * 注意：真实生产必须落库并做审计留痕（谁生成、谁采用/忽略、模型版本）。
 */
public class InMemoryRiskSummaryReportRepository implements RiskSummaryReportRepository {

    private final ConcurrentMap<String, RiskSummaryReport> store = new ConcurrentHashMap<>();

    @Override
    public void save(RiskSummaryReport report) {
        store.put(report.getId(), report);
    }

    @Override
    public Optional<RiskSummaryReport> find(String id) {
        return Optional.ofNullable(store.get(id));
    }
}
