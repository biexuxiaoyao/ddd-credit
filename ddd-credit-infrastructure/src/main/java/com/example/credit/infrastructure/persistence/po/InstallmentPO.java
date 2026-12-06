package com.example.credit.infrastructure.persistence.po;

import com.example.credit.domain.loan.InstallmentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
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
@Table(name = "t_installment")
public class InstallmentPO {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "seq_no")
    private int seqNo;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "principal_due", precision = 14, scale = 2)
    private BigDecimal principalDue;

    @Column(name = "interest_due", precision = 14, scale = 2)
    private BigDecimal interestDue;

    @Column(name = "principal_paid", precision = 14, scale = 2)
    private BigDecimal principalPaid;

    @Column(name = "interest_paid", precision = 14, scale = 2)
    private BigDecimal interestPaid;

    @Enumerated(EnumType.STRING)
    @Column(length = 12)
    private InstallmentStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_no")
    private LoanPO loan;
}
