# Java 专家知识地图（三项目对照版）

> 每个知识点标注：【核心考点】+【项目演示位置】+【高频面试题】。
> 项目映射：EE=ddd-ecommerce · ERP=ddd-erp · CR=ddd-credit。

## 1. Java 语言与 JVM

- 【考点】内存区域/对象逃逸；G1/ZGC 分代与停顿；类加载双亲委派；JIT 逃逸分析栈上分配
- 【演示】三项目均 target 17 运行于 21；建议练习：把额度查询改虚拟线程（JDK21 `Thread.ofVirtual`）
- 【面试】对象一定在堆上吗？G1 什么情况退化 Serial GC？

## 2. JUC 并发编程 ★ 本系列的重头戏

- 【核心考点】
  - CAS/ABA：`TokenBucketRateLimiter`（ERP/CR）——AtomicReference<State> 循环 CAS 更新二元组
  - 位打包技巧：`SlidingWindowRateLimiter`——(second<<20|count) 一次 CAS 更新两个语义
  - 锁条纹：`LocalDistributedLock`——ConcurrentHashMap 分片 ReentrantLock
  - 请求合并：`SingleflightLoader`——putIfAbsent 抢占 + CompletableFuture 共享/异常传播
  - 状态机原子性：`CircuitBreaker`——AtomicReference<State> + 探测许可 CAS
- 【面试】CAS 失败自旋 CPU 100% 怎么办？LongAdder 为什么快？CompletableFuture 异常向等待者如何传播？

## 3. 集合框架

- 【考点】HashMap 1.8 树化/扩容；ConcurrentHashMap 分段→CAS+synchronized 演进
- 【演示】黑名单 `ConcurrentHashMap.newKeySet()`（CR）；并发组件全部基于 CHM
- 【面试】CHM 的 size() 为什么不准？key 可为 null 吗，为什么？

## 4. Spring / Spring Boot

- 【考点】IOC 容器与 Bean 生命周期；AOP 失效场景；事务传播；自动装配
- 【演示/踩坑实录】（**真实踩过的坑，面试可讲**）
  - `@ConditionalOnMissingBean` 用在普通 @Component 上不可靠 → 必须用 `@ConditionalOnProperty` 互斥（ERP messaging 包）
  - 事务边界：领域事件监听器与发布者同事务（EE 下单扣库存强一致）；AFTER_COMMIT 语义差异见手册
  - open-in-view=false 后懒加载必须在事务内（EE 查询服务 readOnly 事务）
- 【面试】@Transactional 什么场景失效？循环依赖如何解决（三级缓存）？

## 5. MySQL

- 【考点】B+ 树与聚簇索引；隔离级别与 MVCC；间隙锁/next-key；深分页；唯一索引兜底幂等
- 【演示】
  - 幂等唯一索引：t_voucher.biz_doc_no UNIQUE（ERP）、t_repayment.external_txn_no UNIQUE（CR）
  - 乐观锁：t_credit_line.version @Version（CR）——UPDATE 带版本，失败即冲突
  - 大表设计：t_ledger_entry 只增不改 + 按 period 归档（ERP）
- 【面试】RR 下有没有幻读？唯一索引冲突和先查后插的并发差异？为什么深分页慢、怎么优化？

## 6. Redis

- 【考点】数据结构选型；持久化；主从/哨兵/集群；分布式锁演进链
- 【演示】
  - 锁演进链完整代码：SETNX→PX→Lua 校验释放→看门狗讨论→RedLock 争议（ERP `RedisDistributedLock`）
  - 缓存三问题全套：布隆过滤器/Singleflight/TTL 抖动（CR `BlacklistCheckerAdapter` 一类覆盖三问题）
  - 双写一致性：延迟双删（ERP `DoubleDeleteExecutor`）→ Canal binlog 方案讨论
- 【面试】锁过期业务没执行完怎么办？为什么释放锁要 Lua？RedLock 为什么被 Martin Kleppmann 质疑？

## 7. 消息队列

- 【考点】消息丢失三环节/重复消费/顺序/堆积；事务消息原理
- 【演示】
  - 本地消息表完整实现（两项目 `outbox` 包）：同事务落库→指数退避重试→死信→对账兜底
  - Kafka/RocketMQ 选型对比 + RocketMQ 事务消息完整代码（docs/kafka-vs-rocketmq.md）
- 【面试】如何保证消息不丢？RocketMQ half 消息回查机制？顺序消息如何实现？

## 8. 分布式系统

- 【考点】CAP/BASE；一致性语义分级；幂等设计三件套；对账
- 【演示】
  - 强一致 vs 最终一致的取舍实录：ERP 费用审批→预算占用同事务（强一致），凭证→金税走 Outbox（最终一致）
  - 幂等三件套：应用守卫+唯一索引+状态机（CR 还款回调）
  - 补偿流：额度占用→放款失败回滚（CR）；还款冲正→额度重占（CR，冒烟修复实录）
- 【面试】TCC 空回滚/悬挂怎么防？本地消息表和事务消息怎么选？

## 9. 微服务与架构

- 【考点】拆分依据（DDD 上下文）；防腐层；端口适配器；配置化切换中间件
- 【演示】三项目同构五模块；`messaging.type=local/kafka`、`concurrence.lock.type=local/redis` 一行配置切换
- 【面试】单体拆微服务的时机？分布式 ID 方案对比（雪花/号段/UUID）？

## 10. 网络与安全

- 【考点】TCP 握手挥手/TLS 握手；HTTP/2；接口安全（防重放/签名）
- 【演示】幂等键 externalTxnNo 即"防重放"业务化落地（CR）
- 【面试】HTTPS 握手耗时在哪，如何优化（会话复用/TLS1.3）？

## 11. 业务域速记

- **ERP**：借货平（凭证借贷必平）、暂估应付、辅助核算、五阶段进销存（订单→收发→库存→凭证→总账）、期末结账
- **信贷**：贷前（进件/风控/审批）→ 贷中（授信额度/支用放款/还款计划）→ 贷后（逾期五级分类/催收/核销）；循环额度=占用/释放；先息后本分摊惯例
- **电商**：下单/支付/履约/逆向，快照替代对象引用

## 12. 学习路线建议（2 周）

1. 第 1~3 天：读 EE 的 order 上下文 + 跑通全流程（建立"聚合=事务边界"直觉）
2. 第 4~7 天：ERP 并发组件逐个单测跑一遍，手改参数观察行为（CAS/状态机手感）
3. 第 8~10 天：CR 贷中链路（锁+乐观锁+幂等+补偿）——资金安全视角
4. 第 11~14 天：对照面试题清单逐题作答，回到代码找证据
