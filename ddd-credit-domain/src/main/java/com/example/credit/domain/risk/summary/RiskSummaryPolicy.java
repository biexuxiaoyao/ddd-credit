package com.example.credit.domain.risk.summary;

import com.example.credit.domain.shared.DomainException;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 风险摘要合规规约（领域服务）。
 *
 * AI 接入的核心风险不是"写不出来"，而是"写错、写多、越权"：
 * 1. 泄露 PII（身份证/手机号/银行卡号）——金融场景一票否决；
 * 2. 写出"批准/拒绝"等审批结论——模型没有审批权限，越权表述会误导操作；
 * 3. 编造不存在的规则 code——摘要必须可追溯到真实规则，否则审计失效。
 *
 * 这些约束属于【信贷风控】业务知识，必须放在领域层：提示词只是第一道防线，
 * 领域规约才是最终裁决，且可以被单元测试穷举覆盖。
 */
public class RiskSummaryPolicy {

    /** 18 位身份证（末位可为 X）。 */
    private static final Pattern ID_CARD_PATTERN =
            Pattern.compile("(?<!\\d)\\d{17}[\\dXx](?!\\d)");

    /** 11 位手机号。 */
    private static final Pattern MOBILE_PATTERN =
            Pattern.compile("(?<!\\d)1[3-9]\\d{9}(?!\\d)");

    /** 16~19 位银行卡号（也覆盖不带分隔符的长数字串）。 */
    private static final Pattern BANK_CARD_PATTERN =
            Pattern.compile("(?<!\\d)\\d{16,19}(?!\\d)");

    /** 决策性表述：出现即拒绝，AI 只能做摘要、不能替人做审批。 */
    private static final List<String> DECISION_WORDS = List.of(
            "批准", "拒绝", "拒贷", "同意放款", "不予通过");

    /** 返回全部违规项；空列表表示合规。 */
    public List<String> violations(String summary, List<String> ruleCodes) {
        List<String> violations = new ArrayList<>();
        if (summary == null || summary.isBlank()) {
            violations.add("风险摘要内容不能为空");
            return violations;
        }
        String text = summary.trim();

        if (ID_CARD_PATTERN.matcher(text).find()) {
            violations.add("摘要中不得出现身份证号");
        }
        if (MOBILE_PATTERN.matcher(text).find()) {
            violations.add("摘要中不得出现手机号");
        }
        if (BANK_CARD_PATTERN.matcher(text).find()) {
            violations.add("摘要中不得出现银行卡号");
        }

        DECISION_WORDS.stream()
                .filter(text::contains)
                .forEach(word -> violations.add("摘要不得包含决策性表述：" + word + "（AI 只做摘要，审批由人完成）"));

        if (ruleCodes == null || ruleCodes.isEmpty()) {
            violations.add("风险摘要至少需要引用 1 条规则 code");
        } else {
            for (String code : ruleCodes) {
                if (code == null || code.isBlank()) {
                    violations.add("规则 code 不能为空");
                } else if (!RiskRuleCode.isKnown(code)) {
                    violations.add("引用了白名单外的规则 code（疑似编造）：" + code);
                }
            }
        }
        return violations;
    }

    /** 不合规直接拒绝，并把全部违规项一次性反馈给调用方。 */
    public void assertCompliant(String summary, List<String> ruleCodes) {
        List<String> violations = violations(summary, ruleCodes);
        if (!violations.isEmpty()) {
            throw new DomainException("AI 风险摘要未通过合规校验：" + String.join("；", violations));
        }
    }
}
