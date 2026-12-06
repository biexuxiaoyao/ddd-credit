package com.example.credit.interfaces.web;

import com.example.credit.application.loan.LoanApplicationService;
import com.example.credit.application.loan.LoanQueryService;
import com.example.credit.application.loan.dto.LoanDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/** 贷中接口：提款（支用）/ 借据查询。 */
@RestController
@RequestMapping("/api/loans")
@RequiredArgsConstructor
public class LoanController {

    private final LoanApplicationService loanApplicationService;
    private final LoanQueryService loanQueryService;

    /** 提款：分布式锁 + 额度占用 + 渠道放款 + 还款计划生成（策略）。 */
    @PostMapping("/withdraw")
    public ApiResponse<String> withdraw(@RequestBody WithdrawCommand command) {
        return ApiResponse.ok(loanApplicationService.withdraw(command.customerId(), command.principal(),
                command.termMonths(), command.annualRate(), command.repaymentType()));
    }

    @GetMapping("/{loanNo}")
    public ApiResponse<LoanDTO> get(@PathVariable String loanNo) {
        return ApiResponse.ok(loanQueryService.get(loanNo));
    }

    public record WithdrawCommand(String customerId, BigDecimal principal, int termMonths,
                                  BigDecimal annualRate, com.example.credit.domain.loan.RepaymentType repaymentType) {
    }
}
