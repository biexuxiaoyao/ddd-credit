package com.example.credit.interfaces.web;

import com.example.credit.application.application.CreateApplicationCommand;
import com.example.credit.application.application.CreditApplicationQueryService;
import com.example.credit.application.application.CreditApplicationService;
import com.example.credit.application.application.RiskApplicationService;
import com.example.credit.application.creditline.dto.RiskReportDTO;
import com.example.credit.application.application.dto.ApplicationDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/** 贷前接口：申请 → 风控评估 → 审批 → 签约。 */
@RestController
@RequestMapping("/api/credit-applications")
@RequiredArgsConstructor
public class ApplicationController {

    private final CreditApplicationService creditApplicationService;
    private final CreditApplicationQueryService creditApplicationQueryService;
    private final RiskApplicationService riskApplicationService;

    @PostMapping
    public ApiResponse<String> create(@RequestBody CreateApplicationCommand command) {
        return ApiResponse.ok(creditApplicationService.create(command));
    }

    @PostMapping("/{applicationNo}/submit")
    public ApiResponse<Void> submit(@PathVariable String applicationNo) {
        creditApplicationService.submit(applicationNo);
        return ApiResponse.ok(null);
    }

    /** 风控评估（规则链 + 征信查询[限流/熔断] + 黑名单[布隆+缓存]）。 */
    @PostMapping("/{applicationNo}/assess")
    public ApiResponse<RiskReportDTO> assess(@PathVariable String applicationNo) {
        return ApiResponse.ok(riskApplicationService.assess(applicationNo));
    }

    @PostMapping("/{applicationNo}/approve")
    public ApiResponse<String> approve(@PathVariable String applicationNo,
                                       @RequestBody ApproveCommand command) {
        return ApiResponse.ok(creditApplicationService.approve(applicationNo,
                command.approvedAmount(), command.annualRate()));
    }

    @PostMapping("/{applicationNo}/reject")
    public ApiResponse<Void> reject(@PathVariable String applicationNo, @RequestBody RejectCommand command) {
        creditApplicationService.reject(applicationNo, command.reason());
        return ApiResponse.ok(null);
    }

    /** 签约 → 授信额度开户（事件驱动）。 */
    @PostMapping("/{applicationNo}/sign")
    public ApiResponse<String> sign(@PathVariable String applicationNo) {
        return ApiResponse.ok(creditApplicationService.sign(applicationNo));
    }

    @GetMapping("/{applicationNo}")
    public ApiResponse<ApplicationDTO> get(@PathVariable String applicationNo) {
        return ApiResponse.ok(creditApplicationQueryService.get(applicationNo));
    }

    public record ApproveCommand(BigDecimal approvedAmount, BigDecimal annualRate) {
    }

    public record RejectCommand(String reason) {
    }
}
