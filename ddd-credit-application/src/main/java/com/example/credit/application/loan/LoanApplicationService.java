package com.example.credit.application.loan;

import com.example.credit.application.concurrence.DistributedLock;
import com.example.credit.application.integration.OutboxPort;
import com.example.credit.domain.creditline.CreditLine;
import com.example.credit.domain.creditline.CreditLineRepository;
import com.example.credit.domain.loan.InstallmentPlan;
import com.example.credit.domain.loan.Loan;
import com.example.credit.domain.loan.LoanFactory;
import com.example.credit.domain.loan.LoanRepository;
import com.example.credit.domain.loan.RepaymentType;
import com.example.credit.domain.loan.strategy.RepaymentStrategy;
import com.example.credit.domain.repayment.PaymentChannelGateway;
import com.example.credit.domain.shared.ResourceNotFoundException;
import com.example.credit.domain.shared.event.DomainEventPublisher;
import com.example.credit.domain.shared.model.Money;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 借据应用服务——提款（支用）用例，本项目最重的编排：
 *
 *   分布式锁(customerId) → 额度占用(幂等+守卫) → 借据创建 → 渠道放款(防腐层)
 *   → 生成还款计划(策略) → 放款落库 → 本地消息表(集成事件) → 领域事件发布
 *
 * 并发三层防护：①分布式锁串行化同一客户的提款；②额度聚合内守卫；③PO乐观锁@Version兜底。
 * 事务原子性：占用额度与借据创建同事务；跨系统通知走本地消息表最终一致。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LoanApplicationService {

    private final CreditLineRepository creditLineRepository;
    private final LoanRepository loanRepository;
    private final LoanFactory loanFactory;
    private final Map<RepaymentType, RepaymentStrategy> strategyRegistry;
    private final PaymentChannelGateway paymentChannelGateway;
    private final DistributedLock distributedLock;
    private final OutboxPort outboxService;
    private final DomainEventPublisher domainEventPublisher;

    /** 提款（支用）。 */
    @Transactional
    public String withdraw(String customerId, BigDecimal principal, int termMonths,
                           BigDecimal annualRate, RepaymentType repaymentType) {
        return distributedLock.executeWithLock("creditline:" + customerId, Duration.ofSeconds(5), () ->
                doWithdraw(customerId, principal, termMonths, annualRate, repaymentType));
    }

    private String doWithdraw(String customerId, BigDecimal principal, int termMonths,
                              BigDecimal annualRate, RepaymentType repaymentType) {
        // 1. 额度占用（聚合守卫 + 占用记录幂等）
        CreditLine creditLine = creditLineRepository.find(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("授信不存在: " + customerId));
        Loan loan = loanFactory.create(customerId, creditLine.getId(), principal, annualRate, termMonths, repaymentType);
        creditLine.occupy(loan.getId(), new Money(principal));
        creditLineRepository.save(creditLine);
        // 2. 渠道放款（防腐层，模拟银企/支付通道）
        var result = paymentChannelGateway.disburse(loan.getId(), new Money(principal), "BANK_CHANNEL");
        if (!result.success()) {
            throw new com.example.credit.domain.shared.DomainException("渠道放款失败: " + result.message());
        }
        // 3. 按还款方式生成还款计划（策略模式）并放款
        RepaymentStrategy strategy = strategyRegistry.get(repaymentType);
        if (strategy == null) {
            throw new com.example.credit.domain.shared.DomainException("不支持的还款方式: " + repaymentType);
        }
        List<InstallmentPlan> plan = strategy.generatePlan(new Money(principal), annualRate,
                termMonths, LocalDate.now().plusMonths(1));
        loan.disburse(result.externalTxnNo(), plan, Instant.now());
        loanRepository.save(loan);
        // 4. 集成事件走本地消息表（资金方对账/短信通知）——最终一致
        outboxService.append("credit.loan.disbursed", Map.of(
                "loanNo", loan.getId(), "customerId", customerId,
                "principal", principal.toString(), "txnNo", result.externalTxnNo()));
        // 5. 进程内领域事件
        domainEventPublisher.publishAll(loan.pullDomainEvents());
        log.info("提款成功 customerId={} loanNo={} principal={}", customerId, loan.getId(), principal);
        return loan.getId();
    }
}
