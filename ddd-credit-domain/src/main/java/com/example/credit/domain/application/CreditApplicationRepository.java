package com.example.credit.domain.application;

import java.util.List;
import java.util.Optional;

public interface CreditApplicationRepository {

    void save(CreditApplication application);

    Optional<CreditApplication> find(String applicationNo);

    List<CreditApplication> findByCustomer(String customerId);
}
