package com.example.credit.interfaces.web;

import com.example.credit.application.collection.script.CollectionScriptApplicationService;
import com.example.credit.application.collection.script.dto.CollectionScriptDraftDTO;
import com.example.credit.domain.collection.script.CollectionStage;
import com.example.credit.domain.shared.DomainException;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 催收话术接口。
 *
 * 注意：这里没有"直接发送/外呼"的接口——话术必须经人工审批通过后，
 * 由催收业务系统按审批结果取用；AI 不能直接触达债务人。
 */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiCollectionController {

    private final CollectionScriptApplicationService collectionScriptApplicationService;

    /** 按借据与阶段生成话术草稿（返回草稿ID，内容需再查询）。 */
    @PostMapping("/collection-scripts")
    public ApiResponse<String> generate(@RequestBody GenerateRequest request) {
        return ApiResponse.ok(collectionScriptApplicationService.generate(
                request.loanId(), parseStage(request.stage())));
    }

    /** 查看话术草稿详情（合规审批工作台）。 */
    @GetMapping("/collection-scripts/{id}")
    public ApiResponse<CollectionScriptDraftDTO> get(@PathVariable String id) {
        return ApiResponse.ok(CollectionScriptDraftDTO.from(collectionScriptApplicationService.get(id)));
    }

    /** 人工审批通过。 */
    @PostMapping("/collection-scripts/{id}/approve")
    public ApiResponse<Void> approve(@PathVariable String id, @RequestBody ReviewRequest request) {
        collectionScriptApplicationService.approve(id, request.reviewer());
        return ApiResponse.ok(null);
    }

    /** 人工驳回。 */
    @PostMapping("/collection-scripts/{id}/reject")
    public ApiResponse<Void> reject(@PathVariable String id, @RequestBody RejectRequest request) {
        collectionScriptApplicationService.reject(id, request.reviewer(), request.reason());
        return ApiResponse.ok(null);
    }

    /** stage 只接受 M1/M2/M3。 */
    public record GenerateRequest(String loanId, String stage) {
    }

    public record ReviewRequest(String reviewer) {
    }

    public record RejectRequest(String reviewer, String reason) {
    }

    /** 阶段非法属于业务参数问题（400），不应落到 500。 */
    private CollectionStage parseStage(String stage) {
        if (stage == null || stage.isBlank()) {
            throw new DomainException("催收阶段不能为空");
        }
        try {
            return CollectionStage.valueOf(stage.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new DomainException("未知催收阶段: " + stage + "（仅支持 M1/M2/M3）");
        }
    }
}
