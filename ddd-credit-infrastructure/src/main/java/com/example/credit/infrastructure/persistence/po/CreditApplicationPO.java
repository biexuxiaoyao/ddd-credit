package com.example.credit.infrastructure.persistence.po;

import com.example.credit.domain.application.CreditApplicationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "t_credit_application")
public class CreditApplicationPO {

    @Id
    @Column(name = "application_no", length = 32)
    private String applicationNo;

    @Column(name = "customer_id", length = 32)
    private String customerId;

    @Column(name = "customer_name", length = 64)
    private String customerName;

    @Column(name = "id_card", length = 18)
    private String idCard;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Column(name = "apply_amount", precision = 14, scale = 2)
    private BigDecimal applyAmount;

    @Column(name = "term_months")
    private int termMonths;

    @Column(name = "monthly_income", precision = 14, scale = 2)
    private BigDecimal monthlyIncome;

    @Column(length = 255)
    private String purpose;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private CreditApplicationStatus status;

    @Column(name = "approved_amount", precision = 14, scale = 2)
    private BigDecimal approvedAmount;

    @Column(name = "approved_annual_rate", precision = 6, scale = 4)
    private BigDecimal approvedAnnualRate;

    @Column(name = "reject_reason", length = 255)
    private String rejectReason;

    @Column(name = "signed_contract_no", length = 32)
    private String signedContractNo;
}
