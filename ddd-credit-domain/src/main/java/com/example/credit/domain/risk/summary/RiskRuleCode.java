package com.example.credit.domain.risk.summary;

/**
 * 风险摘要可引用的规则 code 白名单（防止模型"编造规则"）。
 *
 * 说明：本项目原有的风控规则（{@code AgeRule}/{@code BlacklistRule}/
 * {@code DebtIncomeRatioRule}/{@code CreditBureauRule}）只暴露中文名称，
 * 没有稳定的机器可读 code。AI 场景需要一个不会随提示词漂移的标识，
 * 因此在新增的摘要上下文里补充这份 code → 现有规则 的映射：
 *
 * 1. 白名单属于【风控业务知识】，放在领域层，由聚合与规约共同使用；
 * 2. 模型输出只能命中这里的 code，命中不了的一律视为幻觉（422）；
 * 3. 未来给 RiskRule 增加 code() 时，只需让本枚举引用同一份定义，避免两处漂移。
 */
public enum RiskRuleCode {

    R_AGE("R-AGE", "年龄准入", "申请人年龄是否在 22~60 周岁准入区间"),
    R_BLACKLIST("R-BLACKLIST", "黑名单", "申请人是否命中内部/外部黑名单"),
    R_DTI("R-DTI", "负债收入比", "预估月供 / 月收入是否超过 70% 阈值"),
    R_CREDIT_BUREAU("R-CREDIT_BUREAU", "征信评分", "征信评分是否低于 600 或存在当前逾期");

    private final String code;
    private final String ruleName;
    private final String description;

    RiskRuleCode(String code, String ruleName, String description) {
        this.code = code;
        this.ruleName = ruleName;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getRuleName() {
        return ruleName;
    }

    public String getDescription() {
        return description;
    }

    /** 严格匹配（忽略大小写与首尾空白）；未知 code 返回 null，由调用方决定拒绝还是降级。 */
    public static RiskRuleCode fromCode(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        String normalized = code.trim().toUpperCase();
        for (RiskRuleCode value : values()) {
            if (value.code.equals(normalized)) {
                return value;
            }
        }
        return null;
    }

    public static boolean isKnown(String code) {
        return fromCode(code) != null;
    }
}
