package com.example.credit.infrastructure.ai;

import com.example.credit.application.collection.script.CollectionScriptGenerator;
import com.example.credit.application.risk.summary.RiskSummaryGenerator;
import com.example.credit.domain.collection.script.CollectionScriptDraftRepository;
import com.example.credit.domain.collection.script.CollectionScriptPolicy;
import com.example.credit.domain.risk.summary.RiskSummaryPolicy;
import com.example.credit.domain.risk.summary.RiskSummaryReportRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.openai.api.ResponseFormat;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AI 适配器装配。
 *
 * 设计取舍（与 ddd-ecommerce 保持一致）：
 * 1. 不依赖 Starter 自动装配，按需手动构建 ChatClient——
 *    未配置 Key 时应用照常以 mock 模式启动，不会被无关的语音/图像模型拖垮；
 * 2. 只有 provider=spring-ai 才创建真实 ChatClient Bean，适配器由容器二选一；
 * 3. provider=spring-ai 但 Key 为空时 fail fast，避免"看起来能跑、一调就 401"。
 */
@Configuration
@EnableConfigurationProperties(AiProperties.class)
public class AiConfiguration {

    @Bean
    @ConditionalOnProperty(prefix = "app.ai", name = "provider", havingValue = "spring-ai")
    public ChatClient aiChatClient(AiProperties properties) {
        if (!properties.hasApiKey()) {
            throw new IllegalStateException(
                    "app.ai.provider=spring-ai，但 app.ai.api-key 为空；"
                            + "请设置环境变量 SPRING_AI_OPENAI_API_KEY（或改用 app.ai.provider=mock）");
        }
        OpenAiApi openAiApi = OpenAiApi.builder()
                .apiKey(properties.apiKey())
                .baseUrl(properties.baseUrlOrDefault())
                .build();
        OpenAiChatModel chatModel = OpenAiChatModel.builder()
                .openAiApi(openAiApi)
                .defaultOptions(OpenAiChatOptions.builder()
                        .model(properties.modelOrDefault())
                        // 强制 JSON 输出：兼容 OpenAI 的网关/Ollama 均支持 json_object
                        .responseFormat(ResponseFormat.builder()
                                .type(ResponseFormat.Type.JSON_OBJECT)
                                .build())
                        .build())
                .build();
        return ChatClient.builder(chatModel).build();
    }

    // ---------- 场景 A：贷前风险摘要 ----------

    @Bean
    public RiskSummaryPayloadParser riskSummaryPayloadParser(ObjectMapper objectMapper) {
        return new RiskSummaryPayloadParser(objectMapper);
    }

    @Bean
    public RiskSummaryGenerator riskSummaryGenerator(ObjectProvider<ChatClient> chatClients,
                                                     AiProperties properties,
                                                     RiskSummaryPayloadParser parser) {
        ChatClient chatClient = chatClients.getIfAvailable();
        if (chatClient == null) {
            return new MockRiskSummaryGenerator();
        }
        return new SpringAiRiskSummaryGenerator(chatClient, parser, properties.modelOrDefault());
    }

    @Bean
    public RiskSummaryPolicy riskSummaryPolicy() {
        return new RiskSummaryPolicy();
    }

    @Bean
    public RiskSummaryReportRepository riskSummaryReportRepository() {
        return new InMemoryRiskSummaryReportRepository();
    }

    // ---------- 场景 B：催收话术生成 ----------

    @Bean
    public CollectionScriptPayloadParser collectionScriptPayloadParser(ObjectMapper objectMapper) {
        return new CollectionScriptPayloadParser(objectMapper);
    }

    @Bean
    public CollectionScriptGenerator collectionScriptGenerator(ObjectProvider<ChatClient> chatClients,
                                                               AiProperties properties,
                                                               CollectionScriptPayloadParser parser) {
        ChatClient chatClient = chatClients.getIfAvailable();
        if (chatClient == null) {
            return new MockCollectionScriptGenerator();
        }
        return new SpringAiCollectionScriptGenerator(chatClient, parser, properties.modelOrDefault());
    }

    @Bean
    public CollectionScriptPolicy collectionScriptPolicy() {
        return new CollectionScriptPolicy();
    }

    @Bean
    public CollectionScriptDraftRepository collectionScriptDraftRepository() {
        return new InMemoryCollectionScriptDraftRepository();
    }
}
