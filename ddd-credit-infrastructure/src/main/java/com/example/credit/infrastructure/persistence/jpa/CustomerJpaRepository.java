package com.example.credit.infrastructure.persistence.jpa;

import com.example.credit.infrastructure.persistence.po.CustomerPO;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CustomerJpaRepository extends JpaRepository<CustomerPO, String> {

    Optional<CustomerPO> findByIdCard(String idCard);
}
