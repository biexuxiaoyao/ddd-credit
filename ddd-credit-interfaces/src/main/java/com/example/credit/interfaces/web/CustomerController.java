package com.example.credit.interfaces.web;

import com.example.credit.application.customer.CustomerService;
import com.example.credit.domain.customer.Customer;
import com.example.credit.interfaces.web.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 客户接口（事务脚本风格 CRUD）。 */
@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;

    @PostMapping
    public ApiResponse<String> save(@RequestBody CustomerCommand command) {
        return ApiResponse.ok(customerService.save(command.customerId(), command.name(),
                command.idCard(), command.phone()));
    }

    @GetMapping
    public ApiResponse<List<Customer>> list() {
        return ApiResponse.ok(customerService.list());
    }

    public record CustomerCommand(String customerId, String name, String idCard, String phone) {
    }
}
