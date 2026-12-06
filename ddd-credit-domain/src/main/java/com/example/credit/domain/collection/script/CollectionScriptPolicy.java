package com.example.credit.domain.collection.script;

import com.example.credit.domain.shared.DomainException;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 催收话术合规规约（领域服务）。
 *
 * 这是本项目"强合规"的落点：提示词可以要求模型遵守，但只有领域规约
 * 能在每次生成后【必然】执行、并可被单元测试穷举。监管红线包括：
 * 1. 不得威胁、辱骂、骚扰（爆通讯录/上门/报警/起诉/曝光等）；
 * 2. 不得冒充公检法（公安/法院/检察院）；
 * 3. 不得向第三人披露债务，不得联系通讯录；
 * 4. 不得索要验证码/密码；
 * 5. 必须表明机构身份并给出还款提示——合规话术不只是"不骂人"，还要可识别、可追溯。
 *
 * 规则列表集中维护，便于合规部门评审与版本化；命中即抛 DomainException，
 * 由接口层翻译为 400（业务规则违规），而不是 422（模型输出格式问题）。
 */
public class CollectionScriptPolicy {

    /** 威胁/辱骂/骚扰用语。 */
    private static final List<String> ABUSIVE_WORDS = List.of(
            "爆通讯录", "联系你家人", "上门", "报警", "起诉", "曝光", "不还就",
            "骚扰", "恐吓", "威胁", "辱骂", "坐牢", "老赖", "弄死", "打死", "让你全家",
            "公示", "张贴", "广播");

    /** 冒充/借用公检法名义。 */
    private static final List<String> IMPERSONATION_WORDS = List.of(
            "公安", "法院", "检察院", "警察", "司法", "公检法");

    /** 第三人/通讯录相关表述：不得向第三人披露债务。 */
    private static final List<String> THIRD_PARTY_WORDS = List.of(
            "家人", "父母", "亲属", "亲友", "同事", "通讯录", "联系人", "单位领导", "领导", "村委", "居委会");

    /** 敏感凭证：不得索要验证码/密码。 */
    private static final List<String> CREDENTIAL_WORDS = List.of(
            "验证码", "密码", "动态码", "短信码", "交易密码");

    /** 表明机构身份的关键词（真实实现应校验具体机构名，这里用占位符/关键词演示）。 */
    private static final List<String> IDENTITY_WORDS = List.of(
            "客服", "机构", "信贷", "银行", "消费金融", "金融", "贷后");

    /** 还款提示关键词。 */
    private static final String REPAYMENT_KEYWORD = "还款";

    /** 异常长的连续数字/联系方式（催收话术不需要出现这些信息）。 */
    private static final Pattern CONTACT_PATTERN =
            Pattern.compile("(?<!\\d)1[3-9]\\d{9}(?!\\d)|(?<!\\d)\\d{16,19}(?!\\d)");

    /** 返回全部违规项；空列表表示合规。 */
    public List<String> violations(String script) {
        List<String> violations = new ArrayList<>();
        if (script == null || script.isBlank()) {
            violations.add("催收话术不能为空");
            return violations;
        }
        String text = script.trim();
        int length = text.codePointCount(0, text.length());
        if (length < CollectionScriptDraft.MIN_SCRIPT_LENGTH
                || length > CollectionScriptDraft.MAX_SCRIPT_LENGTH) {
            violations.add("催收话术长度需在 " + CollectionScriptDraft.MIN_SCRIPT_LENGTH + "~"
                    + CollectionScriptDraft.MAX_SCRIPT_LENGTH + " 字之间，实际 " + length);
        }

        ABUSIVE_WORDS.stream()
                .filter(text::contains)
                .forEach(word -> violations.add("含威胁/辱骂/骚扰用语：" + word));
        IMPERSONATION_WORDS.stream()
                .filter(text::contains)
                .forEach(word -> violations.add("不得冒充或借用公检法名义：" + word));
        THIRD_PARTY_WORDS.stream()
                .filter(text::contains)
                .forEach(word -> violations.add("不得向第三人披露债务或联系通讯录：" + word));
        CREDENTIAL_WORDS.stream()
                .filter(text::contains)
                .forEach(word -> violations.add("不得索要验证码/密码：" + word));
        if (CONTACT_PATTERN.matcher(text).find()) {
            violations.add("话术中不得出现手机号/银行卡号等联系方式");
        }

        if (!text.contains(REPAYMENT_KEYWORD)) {
            violations.add("话术必须包含还款提示");
        }
        if (IDENTITY_WORDS.stream().noneMatch(text::contains)) {
            violations.add("话术必须表明机构身份（如客服/机构名）");
        }
        return violations;
    }

    /** 不合规直接拒绝，并把全部违规项一次性反馈给调用方。 */
    public void assertCompliant(String script) {
        List<String> violations = violations(script);
        if (!violations.isEmpty()) {
            throw new DomainException("AI 催收话术未通过合规校验：" + String.join("；", violations));
        }
    }
}
