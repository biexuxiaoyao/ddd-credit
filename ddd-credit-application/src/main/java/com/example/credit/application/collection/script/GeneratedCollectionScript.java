package com.example.credit.application.collection.script;

/**
 * AI 生成的催收话术原始结果（应用层契约）。
 * 注意：它还不是领域对象——必须先过合规规约与聚合不变量，才能转成
 * {@code CollectionScriptDraft}；未校验话术绝不落库、绝不进入审批队列。
 */
public record GeneratedCollectionScript(String script, String model, double confidence) {
}
