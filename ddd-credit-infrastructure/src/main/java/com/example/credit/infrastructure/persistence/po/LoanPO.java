package com.example.credit.infrastructure.persistence.po;

import com.example.credit.domain.loan.LoanStatus;
import com.example.credit.domain.loan.RepaymentType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "t_loan")
public class LoanPO {

    @Id
    @Column(name = "loan_no", length = 32)
    private String loanNo;

    @Column(name = "customer_id", length = 32)
    private String customerId;

    @Column(name = "credit_line_id", length = 32)
    private String creditLineId;

    @Column(name = "principal", precision = 14, scale = 2)
    private BigDecimal principal;

    @Column(name = "annual_rate", precision = 6, scale = 4)
    private BigDecimal annualRate;

    @Column(name = "term_months")
    private int termMonths;

    @Enumerated(EnumType.STRING)
    @Column(name = "repayment_type", length = 20)
    private RepaymentType repaymentType;

    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private LoanStatus status;

    @Column(name = "disbursed_at")
    private Instant disbursedAt;

    @Column(name = "disburse_txn_no", length = 64)
    private String disburseTxnNo;

    @Column(name = "settled_at")
    private Instant settledAt;

    @Column(name = "written_off")
    private boolean writtenOff;

    @OneToMany(mappedBy = "loan", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<InstallmentPO> installments = new ArrayList<>();
}
