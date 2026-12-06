package com.example.credit.infrastructure.ai;

import com.example.credit.application.ai.AiOutputInvalidException;
import com.example.credit.application.collection.script.GeneratedCollectionScript;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 催收话术解析：宽容提取、严格校验。 */
class CollectionScriptPayloadParserTest {

    private final CollectionScriptPayloadParser parser =
            new CollectionScriptPayloadParser(new ObjectMapper());

    @Test
    void 解析带Markdown围栏的JSON() {
        String raw = """
                ```json
                {"script":"您好，这里是XX消费金融客服中心，请尽快完成本期还款，如有困难请联系客服协商。","confidence":0.9}
                ```
                """;

        GeneratedCollectionScript result = parser.parse(raw, "gpt-test");

        assertTrue(result.script().startsWith("您好"));
        assertEquals("gpt-test", result.model());
        assertTrue(result.confidence() > 0.8);
    }

    @Test
    void 忽略模型多返回的字段() {
        String raw = "{\"script\":\"您好，这里是XX消费金融客服中心，请尽快完成本期还款。\","
                + "\"confidence\":0.8,\"extra\":\"ignored\"}";

        assertEquals("gpt-test", parser.parse(raw, "gpt-test").model());
    }

    @Test
    void 非JSON内容被拒绝() {
        assertThrows(AiOutputInvalidException.class, () -> parser.parse("抱歉，我无法生成。", "m"));
    }

    @Test
    void 缺少话术被拒绝() {
        assertThrows(AiOutputInvalidException.class,
                () -> parser.parse("{\"confidence\":0.9}", "m"));
    }

    @Test
    void 置信度越界被拒绝() {
        assertThrows(AiOutputInvalidException.class, () -> parser.parse(
                "{\"script\":\"您好，这里是XX消费金融客服中心，请尽快完成本期还款。\",\"confidence\":1.5}",
                "m"));
    }
}
