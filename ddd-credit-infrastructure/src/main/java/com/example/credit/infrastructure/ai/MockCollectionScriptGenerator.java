package com.example.credit.infrastructure.ai;

import com.example.credit.application.collection.script.CollectionScriptGenerationRequest;
import com.example.credit.application.collection.script.CollectionScriptGenerator;
import com.example.credit.application.collection.script.GeneratedCollectionScript;
import com.example.credit.domain.collection.script.CollectionStage;

/**
 * 确定性催收话术生成器：默认启用，无需 API Key、无网络、可重复。
 *
 * 话术模板本身遵守合规红线：表明机构身份（客服中心）、给出还款提示、
 * 不威胁不辱骂、不冒充公检法、不联系第三人、不索要验证码/密码。
 * 即便如此，仍然要经过领域规约 + 人工审批——模板不是豁免理由。
 */
public class MockCollectionScriptGenerator implements CollectionScriptGenerator {

    @Override
    public GeneratedCollectionScript generate(CollectionScriptGenerationRequest request) {
        String script = switch (request.stage()) {
            case M1 -> "您好，这里是XX消费金融客服中心。您的借款已进入 M1 阶段，请尽快通过官方渠道完成本期还款；"
                    + "如遇困难，可联系客服说明情况并协商还款安排。";
            case M2 -> "您好，这里是XX消费金融客服中心。您的借款逾期时间较长，请尽快通过官方渠道完成还款；"
                    + "如需分期或延期安排，请联系客服协商具体方案。";
            case M3 -> "您好，这里是XX消费金融客服中心。您的借款已进入后期催收阶段，请立即通过官方渠道完成还款；"
                    + "如有还款困难，请联系客服协商处理方案，我们将依法合规跟进。";
        };
        return new GeneratedCollectionScript(script, "mock-deterministic", 0.9);
    }
}
