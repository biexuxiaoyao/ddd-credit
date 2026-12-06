package com.example.credit.domain.customer;

import java.util.List;
import java.util.Optional;

public interface CustomerRepository {

    void save(Customer customer);

    Optional<Customer> find(String customerId);

    Optional<Customer> findByIdCard(String idCard);

    List<Customer> findAll();
}
