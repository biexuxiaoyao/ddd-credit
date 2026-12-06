package com.example.credit.domain.application;

import com.example.credit.domain.shared.AggregateRoot;
import com.example.credit.domain.shared.DomainException;
import com.example.credit.domain.shared.model.Money;
import com.example.credit.domain.application.event.CreditApplicationApprovedEvent;
import com.example.credit.domain.application.event.CreditApplicationSignedEvent;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * 授信申请聚合根（贷前核心）。
 *
 * DDD 要点：
 * 1. 状态机：DRAFT→SUBMITTED→RISK_REVIEWING→APPROVED/REJECTED→SIGNED；
 * 2. 申请人信息做【快照】（姓名/身份证/收入），客户主数据后续变化不影响审批依据；
 * 3. 签约事件触发授信额度开户（事件驱动的跨上下文协作）。
 */
@Getter
public class CreditApplication extends AggregateRoot<String> {

    private final String applicationNo;
    private final String customerId;
    private final String customerName;
    private final String idCard;
    private final LocalDate birthDate;
    private final Money applyAmount;
    private final int termMonths;
    private final Money monthlyIncome;
    private final String purpose;
    private CreditApplicationStatus status;
    private Money approvedAmount;
    private BigDecimal approvedAnnualRate;
    private String rejectReason;
    private String signedContractNo;

    CreditApplication(String applicationNo, String customerId, String customerName, String idCard,
                      LocalDate birthDate, Money applyAmount, int termMonths, Money monthlyIncome, String purpose) {
        Objects.requireNonNull(applicationNo, "申请编号不能为空");
        Objects.requireNonNull(idCard, "身份证号不能为空");
        Objects.requireNonNull(applyAmount, "申请金额不能为空");
        if (termMonths <= 0 || termMonths > 60) {
            throw new DomainException("期限须在1~60个月之间: " + termMonths);
        }
        this.applicationNo = applicationNo;
        this.customerId = customerId;
        this.customerName = customerName;
        this.idCard = idCard;
        this.birthDate = birthDate;
        this.applyAmount = applyAmount;
        this.termMonths = termMonths;
        this.monthlyIncome = monthlyIncome;
        this.purpose = purpose;
        this.status = CreditApplicationStatus.DRAFT;
    }

    /** 仅供基础设施层重建聚合使用。 */
    public static CreditApplication reconstitute(String applicationNo, String customerId, String customerName,
                                                 String idCard, LocalDate birthDate, Money applyAmount,
                                                 int termMonths, Money monthlyIncome, String purpose,
                                                 CreditApplicationStatus status, Money approvedAmount,
                                                 BigDecimal approvedAnnualRate, String rejectReason, String signedContractNo) {
        CreditApplication app = new CreditApplication(applicationNo, customerId, customerName, idCard,
                birthDate, applyAmount, termMonths, monthlyIncome, purpose);
        app.status = status;
        app.approvedAmount = approvedAmount;
        app.approvedAnnualRate = approvedAnnualRate;
        app.rejectReason = rejectReason;
        app.signedContractNo = signedContractNo;
        return app;
    }

    public void submit() {
        if (status != CreditApplicationStatus.DRAFT) {
            throw new DomainException("只有草稿可以提交");
        }
        this.status = CreditApplicationStatus.SUBMITTED;
    }

    public void beginRiskReview() {
        if (status != CreditApplicationStatus.SUBMITTED) {
            throw new DomainException("只有已提交状态可以进入风控审核");
        }
        this.status = CreditApplicationStatus.RISK_REVIEWING;
    }

    /** 风控通过 → 人工审批核准额度与利率。 */
    public void approve(Money approvedAmount, BigDecimal annualRate, Instant ignored) {
        if (status != CreditApplicationStatus.RISK_REVIEWING) {
            throw new DomainException("只有风控审核中状态可以审批通过");
        }
        if (approvedAmount == null || approvedAmount.amount().compareTo(applyAmount.amount()) > 0) {
            throw new DomainException("核准额度不能超过申请额度");
        }
        this.status = CreditApplicationStatus.APPROVED;
        this.approvedAmount = approvedAmount;
        this.approvedAnnualRate = annualRate;
        registerEvent(new CreditApplicationApprovedEvent(applicationNo, customerId,
                approvedAmount, annualRate, termMonths));
    }

    public void reject(String reason) {
        if (status != CreditApplicationStatus.RISK_REVIEWING) {
            throw new DomainException("只有风控审核中状态可以拒绝");
        }
        this.status = CreditApplicationStatus.REJECTED;
        this.rejectReason = reason;
    }

    /** 签约 → 触发授信额度开户。 */
    public void sign(String contractNo) {
        if (status != CreditApplicationStatus.APPROVED) {
            throw new DomainException("只有审批通过状态可以签约");
        }
        this.status = CreditApplicationStatus.SIGNED;
        this.signedContractNo = contractNo;
        registerEvent(new CreditApplicationSignedEvent(applicationNo, customerId, customerName,
                approvedAmount, approvedAnnualRate));
    }

    @Override
    public String getId() {
        return applicationNo;
    }
}
