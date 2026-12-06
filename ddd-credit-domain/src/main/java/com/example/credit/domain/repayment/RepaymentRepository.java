package com.example.credit.domain.repayment;

import java.util.Optional;

public interface RepaymentRepository {

    void save(RepaymentTransaction transaction);

    Optional<RepaymentTransaction> find(String repayNo);

    Optional<RepaymentTransaction> findByExternalTxnNo(String externalTxnNo);
}
