package com.example.credit.infrastructure.persistence.jpa;

import com.example.credit.infrastructure.persistence.po.RepaymentPO;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RepaymentJpaRepository extends JpaRepository<RepaymentPO, String> {

    Optional<RepaymentPO> findByExternalTxnNo(String externalTxnNo);
}
