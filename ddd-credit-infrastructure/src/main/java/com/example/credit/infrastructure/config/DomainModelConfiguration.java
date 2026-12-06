package com.example.credit.infrastructure.config;

import com.example.credit.domain.application.CreditApplicationFactory;
import com.example.credit.domain.collection.CollectionTaskRepository;
import com.example.credit.domain.collection.OverdueScanService;
import com.example.credit.domain.loan.LoanFactory;
import com.example.credit.domain.loan.LoanRepository;
import com.example.credit.domain.loan.RepaymentType;
import com.example.credit.domain.loan.strategy.AnnuityStrategy;
import com.example.credit.domain.loan.strategy.BulletInterestStrategy;
import com.example.credit.domain.loan.strategy.EqualPrincipalStrategy;
import com.example.credit.domain.loan.strategy.RepaymentStrategy;
import com.example.credit.domain.repayment.RepaymentAllocationService;
import com.example.credit.domain.repayment.RepaymentFactory;
import com.example.credit.domain.risk.AgeRule;
import com.example.credit.domain.risk.BlacklistRule;
import com.example.credit.domain.risk.CreditBureauRule;
import com.example.credit.domain.risk.DebtIncomeRatioRule;
import com.example.credit.domain.risk.RiskAssessmentService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** 领域对象装配：领域类保持纯净，由基础设施配置装配进容器。 */
@Configuration
public class DomainModelConfiguration {

    @Bean
    public AnnuityStrategy annuityStrategy() {
        return new AnnuityStrategy();
    }

    @Bean
    public EqualPrincipalStrategy equalPrincipalStrategy() {
        return new EqualPrincipalStrategy();
    }

    @Bean
    public BulletInterestStrategy bulletInterestStrategy() {
        return new BulletInterestStrategy();
    }

    /** 策略注册表：按还款方式路由（Map 注入，新增策略不改调用方——开闭原则）。 */
    @Bean
    public Map<RepaymentType, RepaymentStrategy> strategyRegistry(AnnuityStrategy annuity,
                                                                  EqualPrincipalStrategy equalPrincipal,
                                                                  BulletInterestStrategy bullet) {
        Map<RepaymentType, RepaymentStrategy> registry = new EnumMap<>(RepaymentType.class);
        registry.put(annuity.type(), annuity);
        registry.put(equalPrincipal.type(), equalPrincipal);
        registry.put(bullet.type(), bullet);
        return registry;
    }

    /** 风控规则链（顺序即执行顺序；启停规则改这里即可）。 */
    @Bean
    public RiskAssessmentService riskAssessmentService(AnnuityStrategy annuityStrategy) {
        BigDecimal benchmarkRate = new BigDecimal("0.072");
        return new RiskAssessmentService(List.of(
                new AgeRule(),
                new BlacklistRule(),
                new DebtIncomeRatioRule(),
                new CreditBureauRule()));
    }

    @Bean
    public CreditApplicationFactory creditApplicationFactory() {
        return new CreditApplicationFactory();
    }

    @Bean
    public LoanFactory loanFactory() {
        return new LoanFactory();
    }

    @Bean
    public RepaymentFactory repaymentFactory() {
        return new RepaymentFactory();
    }

    /** 跨聚合适配：领域服务声明的 LoanRepositoryAdapter 用领域仓储实现。 */
    @Bean
    public RepaymentAllocationService repaymentAllocationService(LoanRepository loanRepository) {
        return new RepaymentAllocationService(new RepaymentAllocationService.LoanRepositoryAdapter() {
            @Override
            public com.example.credit.domain.loan.Loan load(String loanNo) {
                return loanRepository.find(loanNo)
                        .orElseThrow(() -> new com.example.credit.domain.shared.ResourceNotFoundException("借据不存在: " + loanNo));
            }

            @Override
            public void save(com.example.credit.domain.loan.Loan loan) {
                loanRepository.save(loan);
            }
        });
    }

    @Bean
    public OverdueScanService overdueScanService(LoanRepository loanRepository,
                                                 CollectionTaskRepository taskRepository) {
        return new OverdueScanService(loanRepository, taskRepository);
    }
}
