package com.example.credit.infrastructure.ai;

import com.example.credit.application.ai.AiOutputInvalidException;
import com.example.credit.application.risk.summary.GeneratedRiskSummary;
import com.example.credit.domain.risk.summary.RiskLevel;
import com.example.credit.domain.risk.summary.RiskRuleCode;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 风险摘要 JSON 解析器：把"模型文本"变成"应用层契约"。
 *
 * 宽容提取（Markdown 围栏/前后解释）+ 严格校验（字段、白名单、枚举、置信度）。
 * 解析失败属于模型输出问题（422），与网络故障（503）严格区分。
 */
public class RiskSummaryPayloadParser {

    private final ObjectMapper objectMapper;

    public RiskSummaryPayloadParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public GeneratedRiskSummary parse(String raw, String model) {
        String json = AiJsonExtractor.extract(raw);
        Payload payload;
        try {
            payload = objectMapper.readValue(json, Payload.class);
        } catch (Exception e) {
            throw new AiOutputInvalidException("风险摘要 JSON 解析失败: " + e.getMessage(), e);
        }

        if (payload.summary() == null || payload.summary().isBlank()) {
            throw new AiOutputInvalidException("风险摘要缺少 summary 字段");
        }
        if (payload.ruleCodes() == null || payload.ruleCodes().isEmpty()) {
            throw new AiOutputInvalidException("风险摘要缺少 ruleCodes 字段（至少引用 1 条规则）");
        }
        LinkedHashSet<String> codes = new LinkedHashSet<>();
        for (String code : payload.ruleCodes()) {
            if (code == null || code.isBlank()) {
                throw new AiOutputInvalidException("风险摘要包含空的规则 code");
            }
            String normalized = code.trim().toUpperCase();
            if (!RiskRuleCode.isKnown(normalized)) {
                throw new AiOutputInvalidException("模型引用了白名单外的规则 code: " + code);
            }
            codes.add(normalized);
        }

        RiskLevel level;
        try {
            level = RiskLevel.valueOf(String.valueOf(payload.suggestedRiskLevel()).trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new AiOutputInvalidException("模型返回了未知的风险等级: " + payload.suggestedRiskLevel());
        }

        double confidence = payload.confidence() == null ? 0.7 : payload.confidence();
        if (confidence < 0 || confidence > 1) {
            throw new AiOutputInvalidException("模型返回的置信度越界: " + confidence);
        }
        return new GeneratedRiskSummary(payload.summary().trim(), new ArrayList<>(codes), level,
                confidence, model);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Payload(String summary, List<String> ruleCodes, String suggestedRiskLevel, Double confidence) {
    }
}
