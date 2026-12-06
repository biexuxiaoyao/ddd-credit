package com.example.credit.infrastructure.repository;

import com.example.credit.domain.repayment.RepaymentRepository;
import com.example.credit.domain.repayment.RepaymentTransaction;
import com.example.credit.infrastructure.persistence.converter.RepaymentConverter;
import com.example.credit.infrastructure.persistence.jpa.RepaymentJpaRepository;
import com.example.credit.infrastructure.persistence.po.RepaymentPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class RepaymentRepositoryImpl implements RepaymentRepository {

    private final RepaymentJpaRepository jpa;

    @Override
    public void save(RepaymentTransaction transaction) {
        RepaymentPO po = jpa.findById(transaction.getId()).orElse(null);
        if (po == null) {
            jpa.save(RepaymentConverter.toPO(transaction));
        } else {
            RepaymentConverter.copy(transaction, po);
            jpa.save(po);
        }
    }

    @Override
    public Optional<RepaymentTransaction> find(String repayNo) {
        return jpa.findById(repayNo).map(RepaymentConverter::toAggregate);
    }

    @Override
    public Optional<RepaymentTransaction> findByExternalTxnNo(String externalTxnNo) {
        return jpa.findByExternalTxnNo(externalTxnNo).map(RepaymentConverter::toAggregate);
    }
}
