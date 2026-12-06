package com.example.credit.infrastructure.persistence.jpa;

import com.example.credit.infrastructure.persistence.po.CreditApplicationPO;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CreditApplicationJpaRepository extends JpaRepository<CreditApplicationPO, String> {

    List<CreditApplicationPO> findByCustomerId(String customerId);
}
