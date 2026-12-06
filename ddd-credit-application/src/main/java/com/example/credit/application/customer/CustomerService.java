package com.example.credit.application.customer;

import com.example.credit.domain.customer.Customer;
import com.example.credit.domain.customer.CustomerRepository;
import com.example.credit.domain.shared.DomainException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 客户服务——事务脚本风格（非 DDD 示范，见建模决策表）。 */
@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;

    @Transactional
    public String save(String customerId, String name, String idCard, String phone) {
        customerRepository.findByIdCard(idCard).ifPresent(existing -> {
            throw new DomainException("该身份证号已开户: " + existing.getCustomerId());
        });
        Customer customer = new Customer(customerId, name, idCard, phone);
        customerRepository.save(customer);
        return customer.getCustomerId();
    }

    @Transactional(readOnly = true)
    public List<Customer> list() {
        return customerRepository.findAll();
    }
}
