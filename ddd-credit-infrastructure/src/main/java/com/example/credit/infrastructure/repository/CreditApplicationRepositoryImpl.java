package com.example.credit.infrastructure.repository;

import com.example.credit.domain.application.CreditApplication;
import com.example.credit.domain.application.CreditApplicationRepository;
import com.example.credit.infrastructure.persistence.converter.CreditApplicationConverter;
import com.example.credit.infrastructure.persistence.jpa.CreditApplicationJpaRepository;
import com.example.credit.infrastructure.persistence.po.CreditApplicationPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class CreditApplicationRepositoryImpl implements CreditApplicationRepository {

    private final CreditApplicationJpaRepository jpa;

    @Override
    public void save(CreditApplication application) {
        CreditApplicationPO po = jpa.findById(application.getId()).orElse(null);
        if (po == null) {
            jpa.save(CreditApplicationConverter.toPO(application));
        } else {
            CreditApplicationConverter.copy(application, po);
            jpa.save(po);
        }
    }

    @Override
    public Optional<CreditApplication> find(String applicationNo) {
        return jpa.findById(applicationNo).map(CreditApplicationConverter::toAggregate);
    }

    @Override
    public List<CreditApplication> findByCustomer(String customerId) {
        return jpa.findByCustomerId(customerId).stream().map(CreditApplicationConverter::toAggregate).toList();
    }
}
