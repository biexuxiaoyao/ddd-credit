package com.example.credit.infrastructure.persistence.jpa;

import com.example.credit.infrastructure.persistence.po.CreditLinePO;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CreditLineJpaRepository extends JpaRepository<CreditLinePO, String> {
}
