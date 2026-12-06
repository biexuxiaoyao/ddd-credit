package com.example.credit.infrastructure.persistence.po;

import com.example.credit.domain.repayment.RepaymentStatus;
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

/** 还款交易 PO。external_txn_no 唯一索引：支付回调幂等的最后一道防线。 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "t_repayment")
public class RepaymentPO {

    @Id
    @Column(name = "repay_no", length = 32)
    private String repayNo;

    @Column(name = "loan_no", length = 32)
    private String loanNo;

    @Column(name = "amount", precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(length = 16)
    private String channel;

    @Column(name = "external_txn_no", length = 64, unique = true)
    private String externalTxnNo;

    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private RepaymentStatus status;

    @Column(name = "pay_txn_no", length = 64)
    private String payTxnNo;

    @Column(name = "success_at")
    private Instant successAt;

    @Column(name = "reversed_at")
    private Instant reversedAt;

    @OneToMany(mappedBy = "repayment", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<AllocationPO> allocations = new ArrayList<>();
}
