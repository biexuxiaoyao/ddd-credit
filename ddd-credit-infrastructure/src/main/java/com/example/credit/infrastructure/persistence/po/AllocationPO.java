package com.example.credit.infrastructure.persistence.po;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "t_repayment_allocation")
public class AllocationPO {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "seq_no")
    private int seqNo;

    @Column(name = "principal", precision = 14, scale = 2)
    private BigDecimal principal;

    @Column(name = "interest", precision = 14, scale = 2)
    private BigDecimal interest;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "repay_no")
    private RepaymentPO repayment;
}
