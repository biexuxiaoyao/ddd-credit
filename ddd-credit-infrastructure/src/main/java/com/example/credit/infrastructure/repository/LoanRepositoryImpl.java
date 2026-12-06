package com.example.credit.infrastructure.repository;

import com.example.credit.domain.loan.Loan;
import com.example.credit.domain.loan.LoanRepository;
import com.example.credit.domain.loan.LoanStatus;
import com.example.credit.infrastructure.persistence.converter.LoanConverter;
import com.example.credit.infrastructure.persistence.jpa.LoanJpaRepository;
import com.example.credit.infrastructure.persistence.po.LoanPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class LoanRepositoryImpl implements LoanRepository {

    private final LoanJpaRepository jpa;

    @Override
    public void save(Loan loan) {
        LoanPO po = jpa.findById(loan.getId()).orElse(null);
        if (po == null) {
            jpa.save(LoanConverter.toPO(loan));
        } else {
            LoanConverter.copy(loan, po);
            jpa.save(po);
        }
    }

    @Override
    public Optional<Loan> find(String loanNo) {
        return jpa.findById(loanNo).map(LoanConverter::toAggregate);
    }

    @Override
    public List<Loan> findByStatus(LoanStatus status) {
        return jpa.findByStatus(status).stream().map(LoanConverter::toAggregate).toList();
    }

    @Override
    public List<Loan> findByCustomer(String customerId) {
        return jpa.findByCustomerId(customerId).stream().map(LoanConverter::toAggregate).toList();
    }
}
