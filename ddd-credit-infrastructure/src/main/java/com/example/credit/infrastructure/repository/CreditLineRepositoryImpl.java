package com.example.credit.infrastructure.repository;

import com.example.credit.domain.creditline.CreditLine;
import com.example.credit.domain.creditline.CreditLineRepository;
import com.example.credit.infrastructure.persistence.converter.CreditLineConverter;
import com.example.credit.infrastructure.persistence.jpa.CreditLineJpaRepository;
import com.example.credit.infrastructure.persistence.po.CreditLinePO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/** 额度仓储实现：@Version 乐观锁由 JPA 管理（并发提款的最终防线）。 */
@Repository
@RequiredArgsConstructor
public class CreditLineRepositoryImpl implements CreditLineRepository {

    private final CreditLineJpaRepository jpa;

    @Override
    public Optional<CreditLine> find(String customerId) {
        return jpa.findById(customerId).map(CreditLineConverter::toAggregate);
    }

    @Override
    public void save(CreditLine creditLine) {
        CreditLinePO po = jpa.findById(creditLine.getId()).orElse(null);
        if (po == null) {
            jpa.save(CreditLineConverter.toPO(creditLine));
        } else {
            CreditLineConverter.copy(creditLine, po);
            jpa.save(po);
        }
    }
}
