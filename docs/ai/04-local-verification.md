# 04 · 本地真实环境验证（Ollama + PostgreSQL）

> 金融场景对"模型胡说"容忍度最低。本次真实验证的最大收获：**护栏能挡住违规，但挡不住"合规但错误"**，人工审批不可省。

## 1. 环境

| 组件 | 配置 |
|---|---|
| Ollama | `qwen2.5:0.5b`（本地唯一对话模型；3B/1.5B 拉取因 registry EOF 失败） |
| API | OpenAI 兼容 `http://localhost:11434`，Key 任意 |
| 数据库 | Docker `postgres:16-alpine`，库 `ddd_credit` |
| 应用 | Spring Boot 3.5.16 + Spring AI 1.1.8，JDK 25 |

```bash
export AI_PROVIDER=spring-ai AI_MODEL=qwen2.5:0.5b
export SPRING_AI_OPENAI_BASE_URL=http://localhost:11434
export SPRING_AI_OPENAI_API_KEY=ollama
export SPRING_PROFILES_ACTIVE=postgres POSTGRES_PASSWORD='***'
mvn spring-boot:run -pl ddd-credit-bootstrap
```

## 2. 数据库验证

- `application-postgres.yml` 启用 PostgreSQL；完整链路（客户 → 进件 → 风控 → 审批 → 签约 → 放款）在 Postgres 上跑通；
- `t_customer`、`t_credit_application` 等数据重启后仍在；
- AI 摘要/话术仍是内存仓储，重启丢失（教学取舍）。

## 3. 从失败到可用的过程（真实踩坑）

### 3.1 风险摘要

| 尝试 | 结果 |
|---|---|
| 仅 `json_object` | 模型把 `APP-1` 当规则 code → 被白名单拒绝（422） |
| 仅 `json_object`（改提示词） | 编造 `R-CREDITOR` → 被白名单拒绝 |
| 仅 `json_object` | `ruleCodes` 输出成字符串 `"[R-AGE, ...]"` → 反序列化失败 |
| **改为 `json_schema`（enum 约束）** | ✅ 成功：4 条合法 code、HIGH、置信度 0.9+，状态 DRAFT |

关键代码：`OpenAiChatOptions.responseFormat(ResponseFormat.Type.JSON_SCHEMA)`，
schema 中的 `ruleCodes.items.enum` 由请求的规则目录动态生成。

> 发现：Ollama 的 OpenAI 兼容接口支持 `json_schema`，但**不支持 `pattern` 正则**（会返回 `invalid JSON schema in format`），schema 里只能用 `enum`/`minLength`/`maxLength` 等基础约束。

### 3.2 催收话术

| 尝试 | 结果 |
|---|---|
| `json_object` | 模型输出纯文本而非 JSON → 422 |
| `json_object` + 前缀提示 | JSON 合法，但话术 16 字、缺"还款" → 400（领域规约拦截） |
| **`json_schema` + 明确开头/长度/关键词 + 示例** | ✅ 生成 `CS-*`，状态 DRAFT，approve 后 APPROVED |

真实输出示例（0.5B）：

> 您好，这里是YY消费金融客服中心。……请您在5%内完成剩余本金的还款……我将为您追加一个新的借款额度……

**这段通过了所有红线规约**（无威胁、无第三人、无验证码、含身份与"还款"），
但语义明显错误（"5%内""追加额度""正常状态"）。这正是"合规 ≠ 正确"的典型案例：
**必须人工审批，且审批人要对业务语义负责。**

## 4. 结论

| 验证项 | 结果 |
|---|---|
| Spring AI → Ollama 链路 | ✅ |
| PII/决策词/规则白名单 | ✅ 多次拦截非法输出 |
| JSON_SCHEMA 结构化输出 | ✅ 解决 code 编造与类型错误 |
| 话术红线规约 | ✅ 拦截缺身份/缺还款/过短 |
| 人工审批状态机 | ✅ DRAFT → APPROVED，AI 无发送权 |
| PostgreSQL 持久化 | ✅ |
| 0.5B 语义正确性 | ⚠️ 不可用于生产；建议 ≥7B 或调用线上大模型 |

## 5. 后续建议

1. **模型升级**：金融场景建议 qwen2.5:7b/14b 或 DeepSeek/Qwen API；
2. **评测集**：为每个场景准备 30~50 条 golden case，统计意图准确率、摘要引用正确率、话术合规率；
3. **规则兜底**：意图分类可先用关键词规则，模型只处理长尾；
4. **置信度**：不要依赖模型自报，改用"规则覆盖度 + 结构完整度 + 检索证据"综合评分；
5. **审计**：真实上线要把模型版本、提示词版本、原始输出哈希一并落库。
