package com.example.credit.infrastructure.persistence.jpa;

import com.example.credit.domain.loan.LoanStatus;
import com.example.credit.infrastructure.persistence.po.LoanPO;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoanJpaRepository extends JpaRepository<LoanPO, String> {

    List<LoanPO> findByStatus(LoanStatus status);

    List<LoanPO> findByCustomerId(String customerId);
}
