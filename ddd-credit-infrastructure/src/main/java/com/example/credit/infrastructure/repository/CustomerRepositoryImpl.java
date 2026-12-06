package com.example.credit.infrastructure.repository;

import com.example.credit.domain.customer.Customer;
import com.example.credit.domain.customer.CustomerRepository;
import com.example.credit.infrastructure.persistence.jpa.CustomerJpaRepository;
import com.example.credit.infrastructure.persistence.po.CustomerPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class CustomerRepositoryImpl implements CustomerRepository {

    private final CustomerJpaRepository jpa;

    @Override
    public void save(Customer customer) {
        CustomerPO po = jpa.findById(customer.getCustomerId()).orElseGet(CustomerPO::new);
        po.setCustomerId(customer.getCustomerId());
        po.setName(customer.getName());
        po.setIdCard(customer.getIdCard());
        po.setPhone(customer.getPhone());
        jpa.save(po);
    }

    @Override
    public Optional<Customer> find(String customerId) {
        return jpa.findById(customerId).map(this::toDomain);
    }

    @Override
    public Optional<Customer> findByIdCard(String idCard) {
        return jpa.findByIdCard(idCard).map(this::toDomain);
    }

    @Override
    public List<Customer> findAll() {
        return jpa.findAll().stream().map(this::toDomain).toList();
    }

    private Customer toDomain(CustomerPO po) {
        return new Customer(po.getCustomerId(), po.getName(), po.getIdCard(), po.getPhone());
    }
}
