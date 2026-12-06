package com.example.credit.application.collection.script;

/**
 * 催收话术生成端口（Port）。
 *
 * 端口在应用层：生成话术本身没有业务不变量；合规红线与状态机在领域层。
 * 基础设施层用 Spring AI 或确定性 Mock 实现，领域模型对 AI 一无所知。
 */
public interface CollectionScriptGenerator {

    GeneratedCollectionScript generate(CollectionScriptGenerationRequest request);
}
