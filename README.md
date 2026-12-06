# ddd-credit · 金融信贷管理系统教学案例

> 以 DDD 四层架构实现的信贷管理系统，覆盖**贷前（进件→风控→审批→签约）→ 贷中（授信额度→支用放款→还款计划→还款冲正）→ 贷后（逾期五级分类→催收→核销）**完整业务链条，内置金融级高并发组件（分布式锁+乐观锁、限流、熔断、幂等三件套、本地消息表、缓存三大问题治理）。
>
> 技术栈：Java 17 · Spring Boot 3.5 · Spring AI 1.1 · JPA + H2 · JUC 手写并发组件 · Kafka/Redis 可切换适配
>
> 三域对照系列：《ddd-ecommerce 电商》《ddd-erp 业财一体化 ERP》《ddd-credit 信贷》——同构五模块，互相印证。

## 0. 业务全景与上下文

| 阶段 | 上下文 | 聚合 | 核心规则 |
|---|---|---|---|
| 贷前 | application | CreditApplication（状态机） | 客户快照；核准额度≤申请额度；签约触发开户 |
| 贷前 | risk | 无聚合（规约链） | 年龄/黑名单/DTI≤70%/征信≥600；规则可插拔 |
| 贷中 | creditline | CreditLine（循环额度） | 不变量 used+frozen≤total；占用增量语义；@Version 乐观锁 |
| 贷中 | loan | Loan + Installment | **∑期次本金==发放本金**；分摊=逾期优先+期内先息后本；逾期为派生状态 |
| 贷中 | repayment | RepaymentTransaction | externalTxnNo 幂等；分配明细持久化（冲正依据） |
| 贷后 | collection | CollectionTask | 五级分类（正常/关注/次级/可疑/损失）；同一借据唯一未结案任务 |

**资金安全三原则**（贯穿代码注释）：①额度变更必须有凭据（占用记录/分配明细）；②状态机守卫每一次流转；③所有资金动作可冲正可对账。

## 1. 建模决策表（哪些场景不用 DDD）

| 场景 | 复杂度 | 选择 | 理由 |
|---|---|---|---|
| 额度/借据/还款 | ★★★★★ | DDD 聚合 | 不变量+状态机+冲正补偿，必须充血 |
| 风控规则 | ★★★★ | 规约(Specification)链 | 规则=可组合可测试的谓词，不落聚合 |
| 还款计划计算 | ★★★★ | **策略模式** | 三种还款方式公式独立，隔离变化点 |
| 客户资料 | ★ | 事务脚本 | 数据密集规则稀疏，聚合是假聚合 |
| 催收任务 | ★★ | 轻聚合 | 状态少规则薄，够用即止 |

## 2. 高并发设计落点（详见 docs/high-concurrency-handbook.md）

| 问题 | 场景 | 本项目实现 |
|---|---|---|
| **并发提款防超占** | 多渠道同时支用 | 分布式锁(`creditline:{customerId}`) + 聚合守卫 + **PO @Version 乐观锁**三层防护 |
| **支付回调防重** | 渠道重复通知 | IdempotentGuard + external_txn_no 唯一索引 + 交易状态机（幂等三件套） |
| **放款分布式事务** | 占用额度+建借据+通知资金方 | 同事务强一致 + 本地消息表集成事件（最终一致） |
| **缓存穿透** | 黑名单恶意查询 | 布隆过滤器短路（`BlacklistCheckerAdapter`） |
| **缓存击穿** | 热点名单过期 | SingleflightLoader 请求合并（10 并发 1 回源，测试佐证） |
| **缓存雪崩** | 批量 key 同时过期 | TTL 随机抖动（CacheTtls.withJitter） |
| **征信接口保护** | 查询按份计费 | 令牌桶限流(429) + 熔断(503) + 降级人工审核建议 |
| **还款冲正补偿** | 撤销交易 | 期次逆向恢复 + 额度增量重占（冒烟实测修复） |

## 3. 核心流程

### 贷前→贷中（事件编排）
```
签约(ApplicationSignedEvent)
  → CreditLineEventHandler 开户（额度=核准额度）
提款(LoanApplicationService.withdraw)
  → 分布式锁 → 额度占用(幂等+守卫) → 借据创建
  → 渠道放款(防腐层：限流+熔断) → 还款计划生成(策略模式)
  → Outbox 集成事件(资金方对账/短信) → LoanDisbursedEvent
还款(RepaymentApplicationService.repay)
  → 幂等守卫 → 渠道代扣 → 跨聚合分摊(领域服务)
  → RepaymentAllocatedEvent → 额度释放(只释放本金)
冲正(reverse)
  → 期次逆向恢复 → RepaymentReversedEvent → 额度增量重占（补偿）
```

### 还款分摊规则（`Loan.allocate`）
1. 逾期期次优先（按期次号升序）；
2. 每期内**先息后本**（信贷行业惯例）；
3. 分配明细随交易持久化——冲正依据；
4. 全部期次结清 → 借据 SETTLED。

## 4. 三个还款策略（公式与测试锚点）

| 方式 | 月供公式 | 不变量测试 |
|---|---|---|
| 等额本息 | M = P·r·(1+r)ⁿ/((1+r)ⁿ−1)，末期尾差调整 | `AnnuityStrategyTest`：∑本金=P、每期总供恒定、利息递减 |
| 等额本金 | 每期本金 P/n 固定，利息=期初剩余×r | `EqualPrincipalStrategyTest`：本金固定、月供递减 |
| 先息后本 | 每期 P·r，末期还全部本金 | `BulletInterestStrategyTest` |

新增还款方式 = 新增一个 Strategy 实现类 + 注册表加一行（开闭原则）。

## 5. 快速开始

```bash
mvn clean test        # 107 个测试（62 领域 + 16 应用 + 29 基础设施）
mvn spring-boot:run -pl ddd-credit-bootstrap   # 端口 8082
```

演示数据：客户 CU001/CU002，黑名单身份证 `330102198501011234`（命中布隆过滤器演示）。

```bash
# 贷前全流程
curl -s -X POST localhost:8082/api/customers -H 'Content-Type: application/json' \
  -d '{"customerId":"CU100","name":"王五","idCard":"33010219951010555X","phone":"13800000003"}'
curl -s -X POST localhost:8082/api/credit-applications -H 'Content-Type: application/json' \
  -d '{"customerId":"CU100","applyAmount":80000,"termMonths":12,"monthlyIncome":20000,"purpose":"装修"}'
curl -s -X POST localhost:8082/api/credit-applications/APP-1/submit
curl -s -X POST localhost:8082/api/credit-applications/APP-1/assess     # 风控报告
curl -s -X POST localhost:8082/api/credit-applications/APP-1/approve \
  -H 'Content-Type: application/json' -d '{"approvedAmount":80000,"annualRate":0.072}'
curl -s -X POST localhost:8082/api/credit-applications/APP-1/sign       # → 额度开户(事件)

# 贷中
curl -s -X POST localhost:8082/api/loans/withdraw -H 'Content-Type: application/json' \
  -d '{"customerId":"CU100","principal":80000,"termMonths":12,"annualRate":0.072,"repaymentType":"ANNUITY"}'
curl -s localhost:8082/api/loans/LN-1            # 12期还款计划
curl -s -X POST localhost:8082/api/repayments -H 'Content-Type: application/json' \
  -d '{"loanNo":"LN-1","amount":8661.90,"channel":"BANK","externalTxnNo":"EXT-1"}'  # 幂等
curl -s -X POST localhost:8082/api/repayments/RP-1/reverse          # 冲正

# 贷后
curl -s -X POST "localhost:8082/api/collection/scan?asOfDate=2027-03-01"
curl -s localhost:8082/api/collection/tasks                          # 五级分类
```

## 6. 黑名单适配器：缓存三大问题一网打尽

`BlacklistCheckerAdapter` 一个类完整演示三级防线（强烈建议精读）：
```
布隆过滤器（防穿透：一定不存在直接拒绝）
  → 缓存 + Singleflight（防击穿：热点过期只回源一次）
    → 精确库 + 空值缓存 + TTL抖动（防雪崩）
```

## 7. 开发流程与中间件

- DDD→SDD→TDD 完整闭环（含真实踩坑彩蛋：月供断言写错被测试抓住）：[docs/sdd-tdd-workflow.md](docs/sdd-tdd-workflow.md)
- Kafka vs RocketMQ 选型 + RocketMQ 事务消息代码（放款场景）：[docs/kafka-vs-rocketmq.md](docs/kafka-vs-rocketmq.md)
- 高并发手册（分布式事务/锁/缓存一致性/三大问题/限流熔断）：[docs/high-concurrency-handbook.md](docs/high-concurrency-handbook.md)
- Java 专家知识地图：[docs/java-expert-knowledge-map.md](docs/java-expert-knowledge-map.md)

## 8. AI 接入：Spring AI 场景

两个场景，完整走通"需求分析 → DDD → SDD → TDD"，文档见 [`docs/ai/`](docs/ai/README.md)。

| 场景 | AI 做什么 | 人做什么 | 关键护栏 |
|---|---|---|---|
| 贷前风险摘要 | 汇总申请信息与规则口径 | 审批人决定是否采用；授信审批仍走原状态机 | PII 拦截、禁决策词、规则 code 白名单、置信度阈值 |
| 催收话术生成 | 按 M1/M2/M3 生成话术草稿 | 合规/主管审批后才能使用 | 禁威胁/冒充公检法/第三人/验证码、必含身份与还款提示 |

**架构**：AI 端口在应用层，Spring AI 只是适配器；领域层零 AI 依赖，聚合刻意不提供"批准/拒绝"或"发送"能力。

```bash
# 默认 Mock，无需 API Key（端口 8082）
mvn spring-boot:run -pl ddd-credit-bootstrap

# 生成风险摘要（先按第 5 节跑通 APP-1）
curl -X POST localhost:8082/api/ai/credit-applications/APP-1/risk-summaries
# 生成催收话术
curl -X POST localhost:8082/api/ai/collection-scripts \
  -H 'Content-Type: application/json' -d '{"loanId":"LN-1","stage":"M1"}'
```

切换真实模型：`export SPRING_AI_OPENAI_API_KEY=... AI_PROVIDER=spring-ai`；兼容 OpenAI 协议的网关通过 `SPRING_AI_OPENAI_BASE_URL` 指定。未配置 Key 时启动即失败（fail fast）。

**面试可讲**：AI 只是书记员、PII 一票否决、规则可追溯、强合规话术的可测试性、503/422/400 分级。
**本地真实验证**：已用本机 Ollama（qwen2.5:0.5b）与 Docker PostgreSQL 跑通真实链路，
记录见 [docs/ai/04-local-verification.md](docs/ai/04-local-verification.md)。
PostgreSQL 为可选 profile：`SPRING_PROFILES_ACTIVE=postgres POSTGRES_PASSWORD=...`。


## 9. 验证记录

- ✅ 107/107 测试通过（策略公式/额度守卫/借据分摊/风控规则链/五级分类/并发组件）
- ✅ 冒烟：贷前 4 规则全过→签约开户→提款占用→等额本金计划→还款释放本金→**冲正额度精确恢复**→逾期扫描建催收任务（次级）
- ✅ 幂等：同 externalTxnNo 重放返回原交易
- 🐛 冒烟期间真实修复：冲正事件缺失、分摊先本后息、占用幂等挡住补偿——已转化为教学注释
