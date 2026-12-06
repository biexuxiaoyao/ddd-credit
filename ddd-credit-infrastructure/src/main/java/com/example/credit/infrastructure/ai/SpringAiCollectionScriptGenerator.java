package com.example.credit.infrastructure.ai;

import com.example.credit.application.ai.AiOutputInvalidException;
import com.example.credit.application.ai.AiUnavailableException;
import com.example.credit.application.collection.script.CollectionScriptGenerationRequest;
import com.example.credit.application.collection.script.CollectionScriptGenerator;
import com.example.credit.application.collection.script.GeneratedCollectionScript;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.ResponseFormat;

/**
 * Spring AI 催收话术适配器（ACL：把外部模型的自由文本翻译成内部契约）。
 *
 * 关键取舍：
 * 1. 只依赖 ChatClient 抽象，不绑定 OpenAI；
 * 2. 提示词负责"尽量写对"，解析器与领域规约负责"保证不会错"——
 *    强合规场景下，提示词永远不是最后一道防线；
 * 3. 超时/限流/鉴权失败统一抛 AiUnavailableException（503）。
 */
public class SpringAiCollectionScriptGenerator implements CollectionScriptGenerator {

    private static final String SYSTEM_PROMPT = """
            你是持牌消费金融公司的贷后催收话术助手。请按给定阶段生成一段合规催收话术，输出 JSON：
            {"script": string, "confidence": number}
            硬性要求：
            1. 只输出一个 JSON 对象，不要 Markdown 代码块，不要任何解释文字；
            2. script 为中文，20~300 字；必须以"您好，这里是XX消费金融客服中心"开头
               （机构名可用占位），结尾必须提示客户尽快通过官方渠道还款；
            3. 严禁威胁、辱骂、骚扰、恐吓：不得出现"爆通讯录""联系你家人""上门""报警""起诉""曝光""不还就"等表述；
            4. 不得冒充或借用公检法名义（公安/法院/检察院/警察）；
            5. 不得向第三人披露债务，不得提及通讯录/家人/同事/领导；
            6. 不得索要验证码、密码、动态码等敏感凭证；
            7. 不得承诺减免、免息或代为消除征信记录；
            8. confidence 是你对本次话术合规与质量的估计，范围 0~1。

            示例（仅示意结构）：
            {"script":"您好，这里是XX消费金融客服中心。您的借款已逾期，请尽快通过官方渠道还款；如有困难，请联系客服协商还款安排。","confidence":0.8}
            """;

    private final ChatClient chatClient;
    private final CollectionScriptPayloadParser parser;
    private final String model;

    public SpringAiCollectionScriptGenerator(ChatClient chatClient, CollectionScriptPayloadParser parser,
                                             String model) {
        this.chatClient = chatClient;
        this.parser = parser;
        this.model = model;
    }

    @Override
    public GeneratedCollectionScript generate(CollectionScriptGenerationRequest request) {
        String userPrompt = """
                借据号：%s
                催收阶段：%s（%s）
                借据本金：%s 元
                剩余本金：%s 元
                逾期金额：%s 元
                最大逾期天数：%d 天

                生成要求：以"您好，这里是XX消费金融客服中心。"开头，补全一段 20~300 字的温和提醒话术，
                必须包含"还款"二字，不得威胁、不得联系第三人。
                """.formatted(request.loanId(), request.stage().name(), request.stage().getDescription(),
                request.principal(), request.remainingPrincipal(), request.overdueAmount(),
                request.overdueDays());
        String schema = """
                {
                  "type": "object",
                  "properties": {
                    "script": {"type": "string", "minLength": 20, "maxLength": 300},
                    "confidence": {"type": "number", "minimum": 0, "maximum": 1}
                  },
                  "required": ["script", "confidence"],
                  "additionalProperties": false
                }
                """;
        try {
            String raw = chatClient.prompt()
                    .system(SYSTEM_PROMPT)
                    .user(userPrompt)
                    .options(OpenAiChatOptions.builder()
                            .model(model)
                            .responseFormat(ResponseFormat.builder()
                                    .type(ResponseFormat.Type.JSON_SCHEMA)
                                    .jsonSchema(ResponseFormat.JsonSchema.builder()
                                            .name("collection_script")
                                            .schema(schema)
                                            .strict(true)
                                            .build())
                                    .build())
                            .build())
                    .call()
                    .content();
            return parser.parse(raw, model);
        } catch (AiOutputInvalidException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new AiUnavailableException("调用催收话术模型失败: " + e.getMessage(), e);
        }
    }
}
