package com.example.credit.domain.loan;

import java.util.List;
import java.util.Optional;

public interface LoanRepository {

    void save(Loan loan);

    Optional<Loan> find(String loanNo);

    List<Loan> findByStatus(LoanStatus status);

    List<Loan> findByCustomer(String customerId);
}
