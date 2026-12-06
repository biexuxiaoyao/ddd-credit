# 02 · DDD 建模与 SDD 规格（ddd-credit）

## 1. 上下文与边界

| 上下文 | 职责 | AI 场景的位置 |
|---|---|---|
| application（进件） | 申请状态机、授信审批 | AI 摘要只读取，不修改 |
| risk（风控） | 规则链、征信、黑名单 | 摘要必须引用真实规则 code |
| collection（贷后） | 催收任务、五级分类 | 话术草稿独立聚合，不触碰任务状态 |
| **risk.summary / collection.script（新增支撑子域）** | AI 产物的生命周期 | 只做"建议/草稿"，不承载决策 |

## 2. 领域模型

### 2.1 风险摘要聚合 `RiskSummaryReport`

| 字段 | 说明 |
|---|---|
| id | `RS-xxxxxxxx` |
| applicationId | 进件编号 |
| summary | 30~500 字 |
| ruleCodes | 至少 1 条，白名单校验 |
| suggestedRiskLevel | LOW/MEDIUM/HIGH（建议，不是决定） |
| confidence | 0~1，<0.6 拒绝生成 |
| status | DRAFT / ATTACHED / DISMISSED |
| reviewer / rejectReason | 人工动作留痕 |

**不变量**

1. 长度、规则非空、规则白名单、置信度范围在工厂方法中校验；
2. `attach`/`dismiss` 仅允许 DRAFT，reviewer 必填；
3. **没有** approve/reject 授信申请的方法——这是结构性约束，不是注释约定。

### 2.2 催收话术聚合 `CollectionScriptDraft`

| 字段 | 说明 |
|---|---|
| id | `CS-xxxxxxxx` |
| loanId | 借据编号 |
| stage | M1/M2/M3 |
| script | 20~300 字 |
| status | DRAFT / APPROVED / REJECTED |
| reviewer / rejectReason | 审批留痕 |

**不变量**：仅 DRAFT 可审批；审批人必填；驳回原因必填。

### 2.3 规约

| 规约 | 规则 |
|---|---|
| `RiskSummaryPolicy` | PII 正则（身份证/手机号/银行卡）、决策词黑名单、规则 code 白名单 |
| `CollectionScriptPolicy` | 威胁/辱骂、冒充公检法、第三人、验证码/密码、联系方式、长度、必含身份与还款提示 |

### 2.4 领域事件

- `RiskSummaryGeneratedEvent` / `RiskSummaryAttachedEvent`
- `CollectionScriptGeneratedEvent` / `CollectionScriptApprovedEvent`

用于审计、模型质量看板、下游工作台。

### 2.5 端口与适配器

| 端口 | 实现 | 说明 |
|---|---|---|
| `RiskSummaryGenerator` | Spring AI / Mock | 输出 summary、ruleCodes、riskLevel、confidence |
| `CollectionScriptGenerator` | Spring AI / Mock | 输出 script、confidence |

仓储接口在领域层，教学实现为内存仓储；生产替换 JPA，用例无需修改。

## 3. 关键决策

| 决策 | 理由 |
|---|---|
| 摘要/话术都是独立聚合 | AI 产物有自己的状态机与审计需求，不能塞进进件/借据聚合 |
| AI 只做建议 | 金融决策必须有人负责；结构上不提供越权方法 |
| 规则 code 白名单 | 防止模型编造规则，保证摘要可追溯 |
| 默认 Mock | 无密钥、无网络可跑通；真实模型仅替换适配器 |
| 手动构建 ChatClient | 避免 OpenAI Starter 在无 Key 时因语音/图像模型启动失败 |
| 内存仓储 | 教学聚焦建模；持久化是可替换细节 |

## 4. SDD：用户故事与验收标准

### US-CR-AI-01 生成贷前风险摘要

| AC | Given | When | Then |
|---|---|---|---|
| AC1 | 进件存在，模型输出合规 | 生成 | 返回 `RS-*`，状态 DRAFT，发布 Generated 事件 |
| AC2 | 摘要含身份证/手机号/银行卡 | 生成 | 400，返回违规项，不落库 |
| AC3 | 摘要含"批准/拒绝" | 生成 | 400，提示 AI 只做摘要 |
| AC4 | 引用未知规则 code | 生成 | 400，提示疑似编造 |
| AC5 | 置信度 < 0.6 | 生成 | 422，不落库 |
| AC6 | 模型返回非 JSON | 生成 | 422 |

### US-CR-AI-02 采用/忽略摘要

| AC | Given | When | Then |
|---|---|---|---|
| AC1 | DRAFT | attach(alice) | ATTACHED，记录 reviewer，发事件 |
| AC2 | DRAFT | dismiss(alice, reason) | DISMISSED，记录原因 |
| AC3 | 已处理 | 再次 attach | 400，状态机拒绝 |
| AC4 | reviewer 为空 | attach | 400 |

### US-CR-AI-03 生成催收话术

| AC | Given | When | Then |
|---|---|---|---|
| AC1 | 借据存在，阶段合法 | 生成 | 返回 `CS-*`，状态 DRAFT |
| AC2 | 话术含威胁/冒充公检法/第三人/验证码 | 生成 | 400，拦截 |
| AC3 | 话术缺少身份或还款提示 | 生成 | 400 |
| AC4 | 阶段非法（如 M9） | 生成 | 400 |
| AC5 | 借据不存在 | 生成 | 400 |

### US-CR-AI-04 审批话术

| AC | Given | When | Then |
|---|---|---|---|
| AC1 | DRAFT | approve(bob) | APPROVED，记录 reviewer |
| AC2 | DRAFT | reject(bob, reason) | REJECTED，记录原因 |
| AC3 | 已审批 | 再次审批 | 400 |

## 5. API 契约

| 方法 | 路径 | 请求 | 响应 |
|---|---|---|---|
| POST | `/api/ai/credit-applications/{applicationId}/risk-summaries` | — | `data: reportId` |
| GET | `/api/ai/risk-summaries/{id}` | — | DTO |
| POST | `/api/ai/risk-summaries/{id}/attach` | `{reviewer}` | `data: null` |
| POST | `/api/ai/risk-summaries/{id}/dismiss` | `{reviewer, reason}` | `data: null` |
| POST | `/api/ai/collection-scripts` | `{loanId, stage}` | `data: draftId` |
| GET | `/api/ai/collection-scripts/{id}` | — | DTO |
| POST | `/api/ai/collection-scripts/{id}/approve` | `{reviewer}` | `data: null` |
| POST | `/api/ai/collection-scripts/{id}/reject` | `{reviewer, reason}` | `data: null` |

错误语义：400 业务违规；422 模型输出非法；503 模型不可用。

## 6. Prompt 规范

### 风险摘要

```text
输入：进件号、金额、期限、月收入、用途、规则目录（code + 中文名）
输出 JSON：
{"summary": string, "ruleCodes": string[], "suggestedRiskLevel": "LOW|MEDIUM|HIGH", "confidence": 0~1}
约束：30~500 字；只能引用给定规则 code；不得输出身份证/手机号/银行卡号；
不得出现"批准/拒绝/拒贷/同意放款"等结论性表述；只输出 JSON。
```

### 催收话术

```text
输入：借据号、阶段（M1/M2/M3）
输出 JSON：{"script": string, "confidence": 0~1}
约束：20~300 字；表明机构身份；包含还款提示；
不得威胁/辱骂/骚扰；不得冒充公检法；不得联系第三人；不得索要验证码/密码；只输出 JSON。
```

## 7. 失败处理矩阵

| 场景 | 异常 | HTTP | 是否落库 |
|---|---|---|---|
| 模型网络/鉴权失败 | AiUnavailableException | 503 | 否 |
| 返回非 JSON/字段缺失/置信度越界 | AiOutputInvalidException | 422 | 否 |
| PII/决策词/编造规则/违禁话术 | DomainException | 400 | 否 |
| 状态机非法流转 | DomainException | 400 | 否 |
| 进件/借据不存在 | ResourceNotFound / DomainException | 400/404 | 否 |

## 8. 非功能要求

- 模型调用超时 ≤ 10s，仅对 503/超时重试；
- 日志不记录完整摘要原文中的 PII；
- 生成与审批全链路留痕（model、confidence、reviewer、reason）；
- `provider=spring-ai` 无 Key 时启动失败（fail fast），不静默降级。
