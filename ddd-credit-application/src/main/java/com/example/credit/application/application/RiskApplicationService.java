package com.example.credit.application.application;

import com.example.credit.application.creditline.dto.RiskReportDTO;
import com.example.credit.domain.application.CreditApplication;
import com.example.credit.domain.application.CreditApplicationRepository;
import com.example.credit.domain.risk.RiskAssessmentService;
import com.example.credit.domain.risk.RiskContext;
import com.example.credit.domain.shared.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 风控应用服务：装配风控上下文（黑名单/征信/月供估算端口）并调用领域评估服务。
 * 注意：征信查询在适配器内有【限流+熔断】保护——规则本身保持纯净。
 */
@Service
@RequiredArgsConstructor
public class RiskApplicationService {

    private final CreditApplicationRepository applicationRepository;
    private final RiskAssessmentService riskAssessmentService;
    private final RiskContext.BlacklistChecker blacklistChecker;
    private final com.example.credit.domain.risk.CreditBureauPort creditBureauPort;
    private final com.example.credit.domain.loan.strategy.AnnuityStrategy annuityStrategy;
    private final java.math.BigDecimal benchmarkAnnualRate =
            new java.math.BigDecimal("0.072"); // 风控测算基准利率（可配置）

    @Transactional
    public RiskReportDTO assess(String applicationNo) {
        CreditApplication application = applicationRepository.find(applicationNo)
                .orElseThrow(() -> new ResourceNotFoundException("授信申请不存在: " + applicationNo));
        application.beginRiskReview();
        applicationRepository.save(application);
        // 月供估算适配器：复用等额本息策略取首期总供（公式单一来源，避免两处实现漂移）
        RiskContext.MonthlyPaymentEstimator estimator = (principal, rate, term) ->
                annuityStrategy.generatePlan(principal, rate, term, java.time.LocalDate.now().plusMonths(1))
                        .get(0).total();
        var context = new RiskContext(blacklistChecker, creditBureauPort, estimator, benchmarkAnnualRate);
        var report = riskAssessmentService.assess(application, context);
        return RiskReportDTO.from(report);
    }
}
