package com.example.credit.infrastructure.persistence.po;

import com.example.credit.domain.creditline.CreditLineStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 授信额度 PO——【乐观锁 @Version】示范：
 * 分布式锁防"串行化重复请求"，@Version 防"丢失更新"（两笔提款同时读到旧余额）。
 * 版本冲突时 JPA 抛 OptimisticLockException → 接口层 409 → 客户端重试。
 * 这是"锁做优化、约束做正确性"的最后一道防线。
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "t_credit_line")
public class CreditLinePO {

    @Id
    @Column(name = "customer_id", length = 32)
    private String customerId;

    @Column(name = "total_amount", precision = 14, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "used", precision = 14, scale = 2)
    private BigDecimal used;

    @Column(name = "frozen", precision = 14, scale = 2)
    private BigDecimal frozen;

    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private CreditLineStatus status;

    @Version
    @Column(name = "version")
    private Long version;

    @OneToMany(mappedBy = "creditLine", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<CreditOccupationPO> occupations = new ArrayList<>();
}
