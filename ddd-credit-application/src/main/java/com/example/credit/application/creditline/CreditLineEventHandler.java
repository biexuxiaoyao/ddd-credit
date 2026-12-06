package com.example.credit.application.creditline;

import com.example.credit.domain.creditline.CreditLine;
import com.example.credit.domain.creditline.CreditLineRepository;
import com.example.credit.domain.application.event.CreditApplicationSignedEvent;
import com.example.credit.domain.repayment.event.RepaymentAllocatedEvent;
import com.example.credit.domain.repayment.event.RepaymentReversedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 授信额度事件监听器：
 * 签约 → 开户；还款成功 → 释放额度（按归还本金）；还款冲正 → 重新占用（补偿）。
 */
@Component
@RequiredArgsConstructor
public class CreditLineEventHandler {

    private final CreditLineRepository creditLineRepository;

    @EventListener
    @Transactional
    public void onSigned(CreditApplicationSignedEvent event) {
        creditLineRepository.find(event.getCustomerId())
                .ifPresentOrElse(line -> { /* 已有授信：跳过（幂等） */ }, () -> {
                    creditLineRepository.save(CreditLine.open(event.getCustomerId(), event.getApprovedAmount()));
                });
    }

    @EventListener
    @Transactional
    public void onRepaymentAllocated(RepaymentAllocatedEvent event) {
        creditLineRepository.find(event.getCustomerId()).ifPresent(line -> {
            line.release(event.getLoanNo(), event.getReleasedPrincipal());
            creditLineRepository.save(line);
        });
    }

    @EventListener
    @Transactional
    public void onRepaymentReversed(RepaymentReversedEvent event) {
        creditLineRepository.find(event.getCustomerId()).ifPresent(line -> {
            line.occupy(event.getLoanNo(), event.getReoccupiedPrincipal());
            creditLineRepository.save(line);
        });
    }
}
