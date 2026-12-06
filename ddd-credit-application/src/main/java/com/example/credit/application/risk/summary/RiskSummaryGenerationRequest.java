package com.example.credit.application.risk.summary;

import java.util.List;

/**
 * 风险摘要生成请求：只携带"写摘要真正需要的上下文"。
 *
 * 设计要点：
 * 1. 不传身份证、手机号、银行卡号等 PII——最小必要原则；
 * 2. 传【规则目录】而不是重新跑规则链：征信/黑名单查询昂贵且有限流配额，
 *    摘要是对已有风控结果的二次表达，不是重新评估；
 * 3. 这是应用层 DTO，不是领域对象：它描述"一次 AI 调用"，不表达业务规则。
 *
 * @param ruleCatalog 本次允许模型引用的规则（code + 中文名），模型不得编造目录外的 code
 */
public record RiskSummaryGenerationRequest(String applicationId, String applyAmount, int termMonths,
                                           String monthlyIncome, String purpose,
                                           List<RiskRuleRef> ruleCatalog) {

    public RiskSummaryGenerationRequest {
        ruleCatalog = ruleCatalog == null ? List.of() : List.copyOf(ruleCatalog);
    }

    /** 规则引用项：code 用于机器校验，name 用于提示词可读性。 */
    public record RiskRuleRef(String code, String name) {
    }
}
