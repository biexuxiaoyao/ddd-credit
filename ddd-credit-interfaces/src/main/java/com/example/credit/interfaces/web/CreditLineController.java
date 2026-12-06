package com.example.credit.interfaces.web;

import com.example.credit.application.creditline.CreditLineQueryService;
import com.example.credit.application.creditline.dto.CreditLineDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 授信额度接口。 */
@RestController
@RequestMapping("/api/credit-lines")
@RequiredArgsConstructor
public class CreditLineController {

    private final CreditLineQueryService creditLineQueryService;

    @GetMapping("/{customerId}")
    public ApiResponse<CreditLineDTO> get(@PathVariable String customerId) {
        return ApiResponse.ok(creditLineQueryService.get(customerId));
    }
}
