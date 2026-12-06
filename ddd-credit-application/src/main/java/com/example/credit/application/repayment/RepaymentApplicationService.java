package com.example.credit.application.repayment;

import com.example.credit.application.concurrence.IdempotentGuard;
import com.example.credit.domain.repayment.AllocationItem;
import com.example.credit.domain.repayment.PaymentChannelGateway;
import com.example.credit.domain.repayment.RepaymentAllocationService;
import com.example.credit.domain.repayment.RepaymentFactory;
import com.example.credit.domain.repayment.RepaymentRepository;
import com.example.credit.domain.repayment.RepaymentTransaction;
import com.example.credit.domain.shared.DomainException;
import com.example.credit.domain.shared.ResourceNotFoundException;
import com.example.credit.domain.shared.event.DomainEventPublisher;
import com.example.credit.domain.shared.model.Money;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 还款应用服务——支付回调处理的教科书场景：
 *
 *   幂等守卫(externalTxnNo) → 渠道代扣(防腐层) → 跨聚合分摊(领域服务)
 *   → 交易确认+落库 → 还款成功事件(额度释放)
 *
 * 幂等三层：①IdempotentGuard；②t_repayment.external_txn_no 唯一索引；③交易状态机。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RepaymentApplicationService {

    private final RepaymentRepository repaymentRepository;
    private final RepaymentFactory repaymentFactory;
    private final RepaymentAllocationService allocationService;
    private final PaymentChannelGateway paymentChannelGateway;
    private final IdempotentGuard idempotentGuard;
    private final DomainEventPublisher domainEventPublisher;

    /** 代扣还款（发起 + 回调合一，演示简化）。 */
    @Transactional
    public String repay(String loanNo, BigDecimal amount, String channel, String externalTxnNo) {
        if (!idempotentGuard.tryBegin("repay:" + externalTxnNo)) {
            log.info("重复还款回调，幂等拦截 externalTxnNo={}", externalTxnNo);
            return repaymentRepository.findByExternalTxnNo(externalTxnNo)
                    .map(RepaymentTransaction::getId)
                    .orElseThrow(() -> new DomainException("重复请求且无历史交易: " + externalTxnNo));
        }
        try {
            RepaymentTransaction transaction = repaymentFactory.create(loanNo,
                    new Money(amount), channel, externalTxnNo);
            repaymentRepository.save(transaction);
            // 渠道代扣（防腐层）
            var result = paymentChannelGateway.collect(transaction.getId(), new Money(amount), channel);
            if (!result.success()) {
                throw new DomainException("渠道代扣失败: " + result.message());
            }
            // 跨聚合分摊（领域服务：借据聚合内先逾期后期次、期内先息后本）
            var allocateResult = allocationService.allocate(transaction, LocalDate.now());
            List<AllocationItem> allocations = allocateResult.allocations();
            transaction.confirmSuccess(result.externalTxnNo(), allocations);
            repaymentRepository.save(transaction);
            domainEventPublisher.publishAll(transaction.pullDomainEvents());
            // 额度释放事件：释放额=归还本金（利息不占用循环额度）
            domainEventPublisher.publish(new com.example.credit.domain.repayment.event.RepaymentAllocatedEvent(
                    transaction.getId(), loanNo, allocateResult.loan().getCustomerId(),
                    transaction.allocatedPrincipal()));
            idempotentGuard.complete("repay:" + externalTxnNo);
            log.info("还款成功 repayNo={} allocations={}", transaction.getId(), allocations.size());
            return transaction.getId();
        } catch (RuntimeException e) {
            idempotentGuard.fail("repay:" + externalTxnNo);
            throw e;
        }
    }

    /** 冲正：恢复期次 + 交易反向 + 重新占用额度（补偿事件，customerId 从借据快照取得）。 */
    @Transactional
    public void reverse(String repayNo) {
        RepaymentTransaction transaction = repaymentRepository.find(repayNo)
                .orElseThrow(() -> new ResourceNotFoundException("还款交易不存在: " + repayNo));
        var loan = allocationService.restore(transaction);
        transaction.reverse();
        repaymentRepository.save(transaction);
        domainEventPublisher.publish(new com.example.credit.domain.repayment.event.RepaymentReversedEvent(
                transaction.getId(), loan.getId(), loan.getCustomerId(), transaction.allocatedPrincipal()));
    }
}
