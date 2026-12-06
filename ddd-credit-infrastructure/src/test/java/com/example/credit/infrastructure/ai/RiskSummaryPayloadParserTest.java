package com.example.credit.infrastructure.ai;

import com.example.credit.application.ai.AiOutputInvalidException;
import com.example.credit.application.risk.summary.GeneratedRiskSummary;
import com.example.credit.domain.risk.summary.RiskLevel;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 风险摘要解析：宽容提取、严格校验（白名单/枚举/置信度）。 */
class RiskSummaryPayloadParserTest {

    private final RiskSummaryPayloadParser parser = new RiskSummaryPayloadParser(new ObjectMapper());

    @Test
    void 解析带Markdown围栏的JSON() {
        String raw = """
                ```json
                {"summary":"申请人申请金额 50000 元、期限 12 个月，月收入 15000 元；规则 R-DTI 提示负债收入比需关注，R-AGE 在准入区间内。","ruleCodes":["R-DTI","R-AGE"],"suggestedRiskLevel":"MEDIUM","confidence":0.88}
                ```
                """;

        GeneratedRiskSummary result = parser.parse(raw, "gpt-test");

        assertEquals("gpt-test", result.model());
        assertEquals(RiskLevel.MEDIUM, result.suggestedRiskLevel());
        assertEquals(List.of("R-DTI", "R-AGE"), result.ruleCodes());
        assertTrue(result.confidence() > 0.8);
    }

    @Test
    void 忽略模型多返回的字段并归一化大小写() {
        String raw = "{\"summary\":\"申请金额 50000 元，规则 R-DTI 提示负债收入比需关注，建议人工复核。\","
                + "\"ruleCodes\":[\"r-dti\"],\"suggestedRiskLevel\":\"high\",\"confidence\":0.8,"
                + "\"extra\":\"ignored\"}";

        GeneratedRiskSummary result = parser.parse(raw, "m");

        assertEquals(List.of("R-DTI"), result.ruleCodes());
        assertEquals(RiskLevel.HIGH, result.suggestedRiskLevel());
    }

    @Test
    void 未知规则code被拒绝() {
        String raw = "{\"summary\":\"申请金额 50000 元，规则 R-FAKE 提示风险，建议人工复核。\","
                + "\"ruleCodes\":[\"R-FAKE\"],\"suggestedRiskLevel\":\"LOW\",\"confidence\":0.8}";
        assertThrows(AiOutputInvalidException.class, () -> parser.parse(raw, "m"));
    }

    @Test
    void 未知风险等级被拒绝() {
        String raw = "{\"summary\":\"申请金额 50000 元，规则 R-DTI 提示负债收入比需关注，建议人工复核。\","
                + "\"ruleCodes\":[\"R-DTI\"],\"suggestedRiskLevel\":\"CRITICAL\",\"confidence\":0.8}";
        assertThrows(AiOutputInvalidException.class, () -> parser.parse(raw, "m"));
    }

    @Test
    void 置信度越界被拒绝() {
        String raw = "{\"summary\":\"申请金额 50000 元，规则 R-DTI 提示负债收入比需关注，建议人工复核。\","
                + "\"ruleCodes\":[\"R-DTI\"],\"suggestedRiskLevel\":\"LOW\",\"confidence\":1.7}";
        assertThrows(AiOutputInvalidException.class, () -> parser.parse(raw, "m"));
    }

    @Test
    void 非JSON内容被拒绝() {
        assertThrows(AiOutputInvalidException.class, () -> parser.parse("抱歉，我无法生成摘要。", "m"));
    }

    @Test
    void 缺少摘要或规则被拒绝() {
        assertThrows(AiOutputInvalidException.class, () -> parser.parse(
                "{\"ruleCodes\":[\"R-DTI\"],\"suggestedRiskLevel\":\"LOW\",\"confidence\":0.8}", "m"));
        assertThrows(AiOutputInvalidException.class, () -> parser.parse(
                "{\"summary\":\"申请金额 50000 元，规则 R-DTI 提示负债收入比需关注，建议人工复核。\","
                        + "\"suggestedRiskLevel\":\"LOW\",\"confidence\":0.8}", "m"));
    }
}
