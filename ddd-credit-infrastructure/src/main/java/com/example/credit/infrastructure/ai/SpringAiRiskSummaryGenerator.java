package com.example.credit.infrastructure.ai;

import com.example.credit.application.ai.AiOutputInvalidException;
import com.example.credit.application.ai.AiUnavailableException;
import com.example.credit.application.risk.summary.GeneratedRiskSummary;
import com.example.credit.application.risk.summary.RiskSummaryGenerationRequest;
import com.example.credit.application.risk.summary.RiskSummaryGenerator;
import com.example.credit.application.risk.summary.RiskSummaryGenerationRequest.RiskRuleRef;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.ResponseFormat;

import java.util.stream.Collectors;

/**
 * Spring AI 风险摘要适配器（ACL：把外部模型的自由文本翻译成内部契约）。
 *
 * 关键取舍：
 * 1. 只依赖 ChatClient 抽象，不绑定 OpenAI——换 DeepSeek/通义只需改配置；
 * 2. 提示词负责"尽量写对"，解析器与领域规约负责"保证不会错"；
 * 3. 超时/限流/鉴权失败统一抛 AiUnavailableException，让上层决定降级（503）。
 */
public class SpringAiRiskSummaryGenerator implements RiskSummaryGenerator {

    private static final String SYSTEM_PROMPT = """
            你是银行贷前审批的风险摘要助手。请根据申请信息与给定规则目录，输出 JSON：
            {"summary": string, "ruleCodes": string[], "suggestedRiskLevel": "LOW|MEDIUM|HIGH", "confidence": number}
            硬性要求：
            1. 只输出一个 JSON 对象，不要 Markdown 代码块，不要任何解释文字；
            2. summary 为中文，30~500 字，只汇总申请要素与规则口径；
            3. 不得做审批结论：禁止出现"批准""拒绝""拒贷""同意放款""不予通过"等决策性表述；
            4. ruleCodes 必须逐字复制"可引用规则目录"中的 code（形如 R-XXX），
               至少 1 条；绝不能填申请编号（如 APP-1）或目录外的 code；
            5. 不得输出身份证号、手机号、银行卡号等任何个人敏感信息；
            6. suggestedRiskLevel 只是风险等级建议（LOW/MEDIUM/HIGH），不是审批结论；
            7. confidence 是你对本次摘要质量的估计，范围 0~1。

            输出示例（仅示意格式）：
            {"summary":"申请人申请装修贷款 80000 元，期限 12 个月，申报月收入 20000 元；可引用规则 R-AGE、R-DTI。建议关注负债收入比，最终由审批人结合材料判断。","ruleCodes":["R-AGE","R-DTI"],"suggestedRiskLevel":"MEDIUM","confidence":0.8}
            """;

    private final ChatClient chatClient;
    private final RiskSummaryPayloadParser parser;
    private final String model;

    public SpringAiRiskSummaryGenerator(ChatClient chatClient, RiskSummaryPayloadParser parser, String model) {
        this.chatClient = chatClient;
        this.parser = parser;
        this.model = model;
    }

    @Override
    public GeneratedRiskSummary generate(RiskSummaryGenerationRequest request) {
        String ruleCatalog = request.ruleCatalog().stream()
                .map(ref -> ref.code() + "（" + ref.name() + "）")
                .collect(Collectors.joining("、"));
        String monthlyIncome = request.monthlyIncome() == null ? "未提供" : request.monthlyIncome();
        String purpose = request.purpose() == null || request.purpose().isBlank()
                ? "未说明" : request.purpose();
        String userPrompt = """
                申请编号：%s
                申请金额：%s 元
                申请期限：%d 个月
                申报月收入：%s 元
                资金用途：%s
                可引用规则目录：%s
                """.formatted(request.applicationId(), request.applyAmount(), request.termMonths(),
                monthlyIncome, purpose, ruleCatalog);
        String schema = """
                {
                  "type": "object",
                  "properties": {
                    "summary": {"type": "string"},
                    "ruleCodes": {"type": "array", "items": {"type": "string",
                      "enum": [%s]}},
                    "suggestedRiskLevel": {"type": "string",
                      "enum": ["LOW", "MEDIUM", "HIGH"]},
                    "confidence": {"type": "number", "minimum": 0, "maximum": 1}
                  },
                  "required": ["summary", "ruleCodes", "suggestedRiskLevel", "confidence"],
                  "additionalProperties": false
                }
                """.formatted(request.ruleCatalog().stream()
                .map(ref -> "\"" + ref.code() + "\"")
                .collect(Collectors.joining(", ")));
        try {
            String raw = chatClient.prompt()
                    .system(SYSTEM_PROMPT)
                    .user(userPrompt)
                    .options(OpenAiChatOptions.builder()
                            .model(model)
                            .responseFormat(ResponseFormat.builder()
                                    .type(ResponseFormat.Type.JSON_SCHEMA)
                                    .jsonSchema(ResponseFormat.JsonSchema.builder()
                                            .name("risk_summary")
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
            throw new AiUnavailableException("调用风险摘要模型失败: " + e.getMessage(), e);
        }
    }
}
