package com.example.credit.domain.creditline;

import java.util.Optional;

public interface CreditLineRepository {

    Optional<CreditLine> find(String customerId);

    void save(CreditLine creditLine);
}
