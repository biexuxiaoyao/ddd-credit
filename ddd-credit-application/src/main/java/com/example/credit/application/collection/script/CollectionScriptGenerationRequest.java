package com.example.credit.application.collection.script;

import com.example.credit.domain.collection.script.CollectionStage;

/**
 * 催收话术生成请求：只携带"写话术真正需要的借据上下文"。
 *
 * 设计要点：
 * 1. 不传债务人姓名、手机号、身份证等 PII——最小必要原则，也避免模型把 PII 写进话术；
 * 2. 传阶段、本金、剩余本金、逾期天数与逾期金额，让话术与案件事实匹配；
 * 3. 这是应用层 DTO，不是领域对象：它描述"一次 AI 调用"，不表达业务规则。
 */
public record CollectionScriptGenerationRequest(String loanId, CollectionStage stage,
                                                String principal, String remainingPrincipal,
                                                String overdueAmount, int overdueDays) {
}
