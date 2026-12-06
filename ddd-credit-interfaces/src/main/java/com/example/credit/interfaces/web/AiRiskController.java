package com.example.credit.interfaces.web;

import com.example.credit.application.risk.summary.RiskSummaryApplicationService;
import com.example.credit.application.risk.summary.dto.RiskSummaryReportDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 贷前风险摘要接口。
 *
 * 注意：这里没有"直接批准/拒绝申请"的接口——摘要只供审批人参考，
 * 授信审批仍走 ApplicationController 的状态机与人工动作。
 */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiRiskController {

    private final RiskSummaryApplicationService riskSummaryApplicationService;

    /** 为进件生成风险摘要（返回摘要ID，内容需再查询）。 */
    @PostMapping("/credit-applications/{applicationId}/risk-summaries")
    public ApiResponse<String> generate(@PathVariable String applicationId) {
        return ApiResponse.ok(riskSummaryApplicationService.generate(applicationId));
    }

    /** 查看风险摘要详情（审批工作台）。 */
    @GetMapping("/risk-summaries/{id}")
    public ApiResponse<RiskSummaryReportDTO> get(@PathVariable String id) {
        return ApiResponse.ok(RiskSummaryReportDTO.from(riskSummaryApplicationService.get(id)));
    }

    /** 审批人采用摘要（仅记录参考关系，不代表审批通过）。 */
    @PostMapping("/risk-summaries/{id}/attach")
    public ApiResponse<Void> attach(@PathVariable String id, @RequestBody AttachRequest request) {
        riskSummaryApplicationService.attach(id, request.reviewer());
        return ApiResponse.ok(null);
    }

    /** 审批人忽略摘要。 */
    @PostMapping("/risk-summaries/{id}/dismiss")
    public ApiResponse<Void> dismiss(@PathVariable String id, @RequestBody DismissRequest request) {
        riskSummaryApplicationService.dismiss(id, request.reviewer(), request.reason());
        return ApiResponse.ok(null);
    }

    public record AttachRequest(String reviewer) {
    }

    public record DismissRequest(String reviewer, String reason) {
    }
}
