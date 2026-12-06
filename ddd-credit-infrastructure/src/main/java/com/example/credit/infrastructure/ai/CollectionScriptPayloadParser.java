package com.example.credit.infrastructure.ai;

import com.example.credit.application.ai.AiOutputInvalidException;
import com.example.credit.application.collection.script.GeneratedCollectionScript;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 催收话术 JSON 解析器：把"模型文本"变成"应用层契约"。
 *
 * 宽容提取 + 严格校验（script 必填、confidence 0~1）。
 * 解析失败属于模型输出问题（422）；合规问题则由领域规约拒绝（400），两者严格区分。
 */
public class CollectionScriptPayloadParser {

    private final ObjectMapper objectMapper;

    public CollectionScriptPayloadParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public GeneratedCollectionScript parse(String raw, String model) {
        String json = AiJsonExtractor.extract(raw);
        Payload payload;
        try {
            payload = objectMapper.readValue(json, Payload.class);
        } catch (Exception e) {
            throw new AiOutputInvalidException("催收话术 JSON 解析失败: " + e.getMessage(), e);
        }
        if (payload.script() == null || payload.script().isBlank()) {
            throw new AiOutputInvalidException("催收话术缺少 script 字段");
        }
        double confidence = payload.confidence() == null ? 0.7 : payload.confidence();
        if (confidence < 0 || confidence > 1) {
            throw new AiOutputInvalidException("模型返回的置信度越界: " + confidence);
        }
        return new GeneratedCollectionScript(payload.script().trim(), model, confidence);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Payload(String script, Double confidence) {
    }
}
