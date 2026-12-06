# 03 · TDD：测试设计与验证记录（ddd-credit）

## 1. 策略

| 层次 | 对象 | 手段 | 联网 |
|---|---|---|---|
| 领域 | 聚合、规约 | 纯 JUnit 5 | 否 |
| 应用 | 用例编排、失败不落库 | Fake 端口/仓储 + 记录型事件发布器 | 否 |
| 基础设施 | JSON 解析、Mock 适配器 | 直接 new + Jackson | 否 |
| 真实模型 | 适配器 | 契约由 Mock 覆盖；网络级集成测试暂不做 | — |

## 2. 测试清单（新增 62 个）

### 领域（34 个）

| 测试类 | 覆盖 |
|---|---|
| `RiskSummaryReportTest` | 长度/规则/置信度/模型标识不变量；attach/dismiss 状态机；reviewer 必填；无审批方法 |
| `RiskSummaryPolicyTest` | 身份证/手机号/银行卡；决策词；未知规则 code |
| `CollectionScriptDraftTest` | 长度、阶段、状态机、审批留痕 |
| `CollectionScriptPolicyTest` | 威胁/辱骂、冒充公检法、第三人、验证码、联系方式、身份与还款提示 |

### 应用（16 个）

| 测试类 | 覆盖 |
|---|---|
| `RiskSummaryApplicationServiceTest` | 生成成功发事件；违规不落库；低置信度拒绝；attach/dismiss；重复处理拒绝 |
| `CollectionScriptApplicationServiceTest` | 生成成功；违规不落库；approve/reject；重复审批拒绝；借据不存在 |

### 基础设施（12 个）

| 测试类 | 覆盖 |
|---|---|
| `RiskSummaryPayloadParserTest` | 围栏 JSON、非法 JSON、未知规则、置信度越界 |
| `CollectionScriptPayloadParserTest` | 围栏 JSON、非法 JSON、缺字段 |

## 3. 红 → 绿 → 重构

以风险摘要为例：

1. **红**：先写"摘要含身份证号必须拒绝"——`RiskSummaryPolicy` 还不存在；
2. **绿**：实现 PII 正则与 `assertCompliant`，测试通过；
3. **红**：补"引用未知规则 code 必须拒绝"——发现只校验了非空；
4. **绿**：引入 `RiskRuleCode` 白名单，聚合与规约双重校验；
5. **红**：补"已 attach 不能再次 attach"——状态机缺失；
6. **绿**：加 `requireDraft()`；
7. **重构**：把"生成 → 解析 → 规约 → 聚合 → 事件"收敛到应用服务，聚合只保留不变量。

## 4. 需求 → 测试映射

| 验收标准 | 测试 |
|---|---|
| PII 拦截 | `RiskSummaryPolicyTest` 身份证/手机号/银行卡用例 |
| 决策词拦截 | `摘要不得包含决策性表述` |
| 规则可追溯 | `引用白名单外的规则 code 被拒绝` |
| 低置信度拒绝 | `低置信度摘要被拒绝`、`RiskSummaryApplicationServiceTest` 对应用例 |
| 状态机 | `attach/dismiss 仅 DRAFT 可流转` |
| 话术红线 | `CollectionScriptPolicyTest` 四类红线用例 |
| 话术必含信息 | `缺少身份/还款提示被拒绝` |

## 5. 运行

```bash
JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home \
mvn -B -Dmaven.repo.local=/path/to/maven-repo clean test
```

## 6. 验证结果

| 模块 | 测试数 | 结果 |
|---|---:|---|
| domain | 62（原 28 + 新增 34） | 全绿 |
| application | 16（新增） | 全绿 |
| infrastructure | 29（原 17 + 新增 12） | 全绿 |
| **合计** | **107** | **BUILD SUCCESS** |

冒烟验证（默认 mock，端口 18082）：

- 完整链路：客户 → 进件 → 提交 → 风控 → 审批 → 签约 → 放款 → 生成 `LN-1`；
- `POST /api/ai/credit-applications/APP-1/risk-summaries` → `RS-*`，规则引用 `R-AGE/R-BLACKLIST/R-DTI/R-CREDIT_BUREAU`，状态 DRAFT；
- `attach` 后 ATTACHED，reviewer 记录成功；
- `POST /api/ai/collection-scripts` → `CS-*`，状态 DRAFT；`approve` 后 APPROVED；
- 非法阶段返回 400。

## 7. 未覆盖与后续

- 真实模型网络级测试：需录制回放或契约测试；
- 并发审批：内存仓储 + 无锁，生产需 JPA 乐观锁；
- 规则 code 与 `RiskRule` 的映射：当前新增 `RiskRuleCode` 白名单，后续应让规则实现直接提供稳定 code；
- 风控报告未持久化：生产应传入"本次实际命中规则"而非规则目录；
- 话术置信度未落库：审计需要时可补字段与事件。
