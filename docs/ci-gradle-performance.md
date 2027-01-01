# Gradle 构建性能与 CI 优化

## 1. 先测量再优化

记录 CI 每个 Job/Step 耗时、Gradle 总耗时、依赖下载时间、配置阶段和执行阶段。使用 Gradle --profile 或 Build Scan（遵守团队数据政策）定位瓶颈；不要凭感觉添加缓存。

## 2. 几种容易混淆的机制

| 机制 | 主要目标 | 关键点 |
|---|---|---|
| Incremental Build | 避免重复执行未变化任务 | 任务输入/输出声明正确 |
| Build Cache | 复用任务输出 | 本地或远端缓存，需可复用任务 |
| Dependency Cache | 复用已解析/下载依赖 | 不等于任务输出缓存 |
| Configuration Cache | 复用配置阶段结果 | 插件和构建逻辑必须兼容 |
| Gradle Daemon | 复用 Gradle JVM 进程 | CI Runner 生命周期短时收益有限 |
| Configuration Avoidance | 延迟配置不需要的任务 | 使用注册/Provider API 等惰性模型 |

缓存不等于构建正确性证明；错误输入声明可能让缓存复用错误结果。

## 3. CI 中的 Gradle 缓存

优先采用 Gradle 官方 GitHub Actions 集成，并了解其缓存内容、key 和失效策略。缓存命中只代表可复用数据命中，不代表任务成功。疑似缓存污染时可用干净环境验证，不要把“清缓存”作为第一反应。

## 4. Configuration Cache

启用前检查插件兼容性和构建逻辑副作用。避免在配置阶段读取不稳定环境、直接访问 Project/Gradle 全局状态或执行不受支持操作。逐步启用并检查报告，不要一次性把失败归结为 Gradle 缺陷。

## 5. 依赖锁定与验证

- Dependency Locking：锁定解析出的依赖版本，减少不同时间解析漂移。
- Dependency Verification：校验依赖制品 checksum/signature，降低制品被替换风险。
- Version Catalog：集中管理版本别名，但它本身不等于依赖锁定。
- 仓库策略：明确允许的 Maven 仓库，避免无意引入未知来源。

升级依赖时更新锁文件/校验元数据，并审查差异。

## 6. 多模块项目优化

- 把高复用、低耦合逻辑拆成合理模块，不为追求模块数量而拆分。
- 避免不必要的跨模块依赖和全量重编译。
- 任务输入输出声明准确。
- 避免在配置阶段做昂贵 I/O。
- 对 convention plugin 和 build logic 做测试。
- 对 CI 任务按风险分层，不让每个 PR 都跑所有昂贵矩阵。

## 7. 建议观测指标

- PR CI 总耗时与 P50/P95。
- 各 Job 排队时间和执行时间。
- Cache hit/miss 率。
- 测试失败率与 flaky 比例。
- 失败重跑成功率。
- 每次 PR 的 Runner 分钟数。
- Release 构建可复现性。

## 8. 实验

对一个稳定模块记录基线；分别启用/关闭 Build Cache、Configuration Cache，比较干净构建与增量构建。报告机器、JDK、Gradle、任务、运行次数和结果，避免用单次测量得出结论。
