# AI 接入总览（ddd-credit）

本目录记录信贷项目两个 AI 场景的落地：**需求分析 → DDD → SDD → TDD**。
金融场景的特殊性在于：AI 可以"帮忙看材料"，但绝不能"替人做决定"，更不能泄露 PII。

## 1. 两个场景

| 编号 | 场景 | 类型 | AI 的角色 | 人的角色 |
|---|---|---|---|---|
| S1 | 贷前风险摘要 | 写路径（advisory） | 汇总申请信息与规则口径 | 审批人决定是否采用，授信审批仍走原状态机 |
| S2 | 催收话术生成 | 写路径（强合规） | 按阶段生成话术草稿 | 合规/主管审批后才能使用 |

## 2. 架构

```
Controller → ApplicationService → Port ← SpringAiAdapter / MockAdapter
                    ↓
              Domain（聚合/规约/事件）← 零 AI 依赖
```

- AI 输出先解析（宽容提取 JSON）、再校验（PII/决策词/规则白名单/违禁话术），最后才进入聚合；
- `provider=mock` 为默认，无需密钥、无网络即可跑通全部测试；
- `provider=spring-ai` 时手动构建 `OpenAiChatModel` + `ChatClient`，不依赖 Starter 自动装配；
- 风险摘要聚合**刻意没有**"批准/拒绝申请"的方法；话术聚合**刻意没有**"发送/外呼"的方法。

## 3. 快速体验

```bash
# 默认 mock，端口 8082
mvn spring-boot:run -pl ddd-credit-bootstrap

# 先按 README 第 5 节跑通：客户 → 进件 → 提交 → 风控 → 审批 → 签约 → 放款
# 然后生成风险摘要
curl -s -X POST localhost:8082/api/ai/credit-applications/APP-1/risk-summaries
# => {"code":0,...,"data":"RS-xxxxxxxx"}

curl -s localhost:8082/api/ai/risk-summaries/RS-xxxxxxxx

curl -s -X POST localhost:8082/api/ai/risk-summaries/RS-xxxxxxxx/attach \
  -H 'Content-Type: application/json' -d '{"reviewer":"alice"}'

# 生成催收话术
curl -s -X POST localhost:8082/api/ai/collection-scripts \
  -H 'Content-Type: application/json' -d '{"loanId":"LN-1","stage":"M1"}'

curl -s -X POST localhost:8082/api/ai/collection-scripts/CS-xxxxxxxx/approve \
  -H 'Content-Type: application/json' -d '{"reviewer":"bob"}'
```

## 4. 切换真实模型

```bash
export SPRING_AI_OPENAI_API_KEY=sk-...
export AI_PROVIDER=spring-ai
# 可选：AI_MODEL、SPRING_AI_OPENAI_BASE_URL（DeepSeek/通义等 OpenAI 兼容网关）
mvn spring-boot:run -pl ddd-credit-bootstrap
```

`provider=spring-ai` 但未配置 Key 时启动直接失败并提示原因（fail fast）。

## 5. 文档导航

| 文档 | 内容 |
|---|---|
| [01-requirements.md](01-requirements.md) | 需求分析：问题、角色、场景、非目标、风险、指标 |
| [02-ddd-sdd.md](02-ddd-sdd.md) | DDD 模型、SDD 验收标准、API、Prompt、护栏 |
| [04-local-verification.md](04-local-verification.md) | 本地 Ollama + PostgreSQL 真实验证记录 |
| [03-tdd.md](03-tdd.md) | 测试策略、清单、红绿过程、验证结果 |

## 6. 面试可讲的五个点

1. **AI 只是书记员**：摘要聚合不提供审批方法，越权在模型层就被结构性阻断；
2. **PII 一票否决**：身份证/手机号/银行卡号用领域规约拦截，而不是靠提示词；
3. **可追溯**：每条摘要必须引用白名单内的真实规则 code，编造 code 直接拒绝；
4. **强合规话术**：威胁/冒充公检法/第三人/验证码四类红线可穷举测试；
5. **失败分级**：503（模型不可用）/422（输出非法）/400（业务违规）语义清晰。
