package com.example.credit.infrastructure.persistence.jpa;

import com.example.credit.domain.collection.CollectionStatus;
import com.example.credit.infrastructure.persistence.po.CollectionTaskPO;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CollectionTaskJpaRepository extends JpaRepository<CollectionTaskPO, String> {

    Optional<CollectionTaskPO> findFirstByLoanNoAndStatus(String loanNo, CollectionStatus status);
}
