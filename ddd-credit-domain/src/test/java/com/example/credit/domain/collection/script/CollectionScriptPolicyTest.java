package com.example.credit.domain.collection.script;

import com.example.credit.domain.shared.DomainException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 催收话术合规规约：威胁、冒充公检法、第三人、验证码、身份与还款提示。 */
class CollectionScriptPolicyTest {

    private final CollectionScriptPolicy policy = new CollectionScriptPolicy();

    private static final String VALID_SCRIPT =
            "您好，这里是XX消费金融客服中心，请尽快通过官方渠道完成本期还款，如有困难请联系客服协商。";

    @Test
    void 合规话术通过() {
        assertDoesNotThrow(() -> policy.assertCompliant(VALID_SCRIPT));
    }

    @Test
    void 威胁爆通讯录被拒绝() {
        String script = "您好，这里是XX消费金融客服中心，请尽快还款，否则我们将爆通讯录并联系你家人。";
        assertThrows(DomainException.class, () -> policy.assertCompliant(script));
        assertTrue(policy.violations(script).stream().anyMatch(v -> v.contains("威胁")));
    }

    @Test
    void 威胁上门或起诉被拒绝() {
        assertThrows(DomainException.class, () -> policy.assertCompliant(
                "您好，这里是XX消费金融客服中心，请尽快还款，否则明天安排人员上门。"));
        assertThrows(DomainException.class, () -> policy.assertCompliant(
                "您好，这里是XX消费金融客服中心，请尽快还款，否则我们将起诉你。"));
    }

    @Test
    void 冒充公检法被拒绝() {
        String script = "这里是XX消费金融客服中心，也是法院执行部门，请尽快还款，否则依法处理。";
        assertThrows(DomainException.class, () -> policy.assertCompliant(script));
        assertTrue(policy.violations(script).stream().anyMatch(v -> v.contains("公检法")));
    }

    @Test
    void 向第三人披露债务被拒绝() {
        String script = "您好，这里是XX消费金融客服中心，请转告你的父母尽快还款，否则影响全家。";
        assertThrows(DomainException.class, () -> policy.assertCompliant(script));
        assertTrue(policy.violations(script).stream().anyMatch(v -> v.contains("第三人")));
    }

    @Test
    void 索要验证码或密码被拒绝() {
        String script = "您好，这里是XX消费金融客服中心，请提供短信验证码完成还款操作，谢谢配合。";
        assertThrows(DomainException.class, () -> policy.assertCompliant(script));
        assertTrue(policy.violations(script).stream().anyMatch(v -> v.contains("验证码")));
    }

    @Test
    void 缺少机构身份被拒绝() {
        String script = "请尽快通过官方渠道完成本期还款，如有困难可以与我们协商处理。";
        assertThrows(DomainException.class, () -> policy.assertCompliant(script));
        assertTrue(policy.violations(script).stream().anyMatch(v -> v.contains("机构身份")));
    }

    @Test
    void 缺少还款提示被拒绝() {
        String script = "您好，这里是XX消费金融客服中心，请尽快处理当前欠款，避免产生更多费用。";
        assertThrows(DomainException.class, () -> policy.assertCompliant(script));
        assertTrue(policy.violations(script).stream().anyMatch(v -> v.contains("还款提示")));
    }

    @Test
    void 话术过短或过长被拒绝() {
        assertThrows(DomainException.class, () -> policy.assertCompliant("请尽快还款"));
        assertThrows(DomainException.class, () -> policy.assertCompliant("话".repeat(301)));
    }
}
