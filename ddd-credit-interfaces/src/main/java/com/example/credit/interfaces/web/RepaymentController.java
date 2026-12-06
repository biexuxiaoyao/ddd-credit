package com.example.credit.interfaces.web;

import com.example.credit.application.repayment.RepaymentApplicationService;
import com.example.credit.application.repayment.RepaymentQueryService;
import com.example.credit.application.repayment.dto.RepaymentDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/** 还款接口（代扣 + 冲正）。 */
@RestController
@RequestMapping("/api/repayments")
@RequiredArgsConstructor
public class RepaymentController {

    private final RepaymentApplicationService repaymentApplicationService;
    private final RepaymentQueryService repaymentQueryService;

    /** 代扣还款：幂等守卫 + 渠道代扣 + 跨聚合分摊 + 额度释放事件。 */
    @PostMapping
    public ApiResponse<String> repay(@RequestBody RepayCommand command) {
        return ApiResponse.ok(repaymentApplicationService.repay(command.loanNo(), command.amount(),
                command.channel(), command.externalTxnNo()));
    }

    /** 冲正：恢复期次 + 重新占用额度（补偿）。 */
    @PostMapping("/{repayNo}/reverse")
    public ApiResponse<Void> reverse(@PathVariable String repayNo) {
        repaymentApplicationService.reverse(repayNo);
        return ApiResponse.ok(null);
    }

    @GetMapping("/{repayNo}")
    public ApiResponse<RepaymentDTO> get(@PathVariable String repayNo) {
        return ApiResponse.ok(repaymentQueryService.get(repayNo));
    }

    public record RepayCommand(String loanNo, BigDecimal amount, String channel, String externalTxnNo) {
    }
}
