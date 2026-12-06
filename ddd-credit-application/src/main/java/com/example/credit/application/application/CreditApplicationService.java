package com.example.credit.application.application;

import com.example.credit.application.application.dto.ApplicationDTO;
import com.example.credit.domain.application.CreditApplication;
import com.example.credit.domain.application.CreditApplicationFactory;
import com.example.credit.domain.application.CreditApplicationRepository;
import com.example.credit.domain.customer.Customer;
import com.example.credit.domain.customer.CustomerRepository;
import com.example.credit.domain.shared.ResourceNotFoundException;
import com.example.credit.domain.shared.event.DomainEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/** 授信申请应用服务（贷前用例编排）。 */
@Service
@RequiredArgsConstructor
public class CreditApplicationService {

    private final CreditApplicationRepository applicationRepository;
    private final CreditApplicationFactory applicationFactory;
    private final CustomerRepository customerRepository;
    private final DomainEventPublisher domainEventPublisher;

    @Transactional
    public String create(CreateApplicationCommand command) {
        Customer customer = customerRepository.find(command.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("客户不存在: " + command.customerId()));
        // 客户信息做快照进申请（主数据后续变化不影响审批依据）
        CreditApplication application = applicationFactory.create(customer.getCustomerId(),
                customer.getName(), customer.getIdCard(), customerBirthDate(command, customer),
                command.applyAmount(), command.termMonths(), command.monthlyIncome(), command.purpose());
        applicationRepository.save(application);
        return application.getId();
    }

    private java.time.LocalDate customerBirthDate(CreateApplicationCommand command, Customer customer) {
        // 演示简化：从身份证号推算出生日期（真实系统由客户资料维护）
        String idCard = customer.getIdCard();
        String birth = idCard.substring(6, 10) + "-" + idCard.substring(10, 12) + "-" + idCard.substring(12, 14);
        return java.time.LocalDate.parse(birth);
    }

    @Transactional
    public void submit(String applicationNo) {
        CreditApplication application = load(applicationNo);
        application.submit();
        applicationRepository.save(application);
        domainEventPublisher.publishAll(application.pullDomainEvents());
    }

    @Transactional
    public void beginRiskReview(String applicationNo) {
        CreditApplication application = load(applicationNo);
        application.beginRiskReview();
        applicationRepository.save(application);
    }

    @Transactional
    public String approve(String applicationNo, BigDecimal approvedAmount, BigDecimal annualRate) {
        CreditApplication application = load(applicationNo);
        application.approve(new com.example.credit.domain.shared.model.Money(approvedAmount),
                annualRate, java.time.Instant.now());
        applicationRepository.save(application);
        domainEventPublisher.publishAll(application.pullDomainEvents());
        return application.getId();
    }

    @Transactional
    public void reject(String applicationNo, String reason) {
        CreditApplication application = load(applicationNo);
        application.reject(reason);
        applicationRepository.save(application);
    }

    /** 签约 → CreditApplicationSignedEvent → 授信额度上下文开户（事件驱动）。 */
    @Transactional
    public String sign(String applicationNo) {
        CreditApplication application = load(applicationNo);
        String contractNo = "CT-" + applicationNo;
        application.sign(contractNo);
        applicationRepository.save(application);
        domainEventPublisher.publishAll(application.pullDomainEvents());
        return contractNo;
    }

    private CreditApplication load(String applicationNo) {
        return applicationRepository.find(applicationNo)
                .orElseThrow(() -> new ResourceNotFoundException("授信申请不存在: " + applicationNo));
    }
}
