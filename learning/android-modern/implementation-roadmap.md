# Android Modern 案例实现路线

22 篇讲义已经构成课程目录；可运行代码按依赖顺序逐批补齐。每一批必须有真实源码、可重复构建命令、自动化测试和文档说明，不能只创建空模块或空页面。

## 实施批次

| 批次 | 案例 | 实现内容 | 完成条件 |
|---|---|---|---|
| A | 01–04 | Fragment Binding、ViewModel/SavedStateHandle、协程、UDF/UiState | Sample app 可运行；JVM 测试通过；设备手工矩阵记录 |
| B | 05–09 | Retrofit/OkHttp、Room、DataStore、Navigation、Hilt | 网络 Mock、DB migration、Repository 测试、导航/DI 验收 |
| C | 10–14 | Paging、WorkManager、Compose、Effects、View/Compose 互操作 | Paging/Worker 测试、Compose UI 测试、互操作 Demo |
| D | 15–17 | 测试体系、R8/Release、Adaptive UI | Release smoke、mapping 归档、窗口尺寸测试 |
| E | 18 | 离线优先目录综合项目 | Room 为本地事实源、待同步操作持久化、WorkManager 幂等重试、账号隔离 |
| F | 19–22 | KMP、Edge-to-edge、Passkeys、Photo Picker | 独立 sample/模块、平台版本矩阵、最小权限验证 |

## 模块拆分决策

- 案例 01–04 共用一个轻量宿主，强调 Fragment 生命周期与页面状态基础。
- 案例 05–11 在真实数据层边界明确后，再抽取 core:data、core:network、core:database 等模块。
- 案例 12–14 涉及 Compose 编译插件和 View/Compose 互操作，允许单独 sample，避免污染基础 View 工程。
- 案例 15–17 需要独立测试、Release、Benchmark 和窗口尺寸配置时，按能力拆分。
- 案例 18 是最终综合项目，不把课程示例简单复制成一个巨大 app module。
- 案例 19–22 根据平台约束拆分；Passkeys、Photo Picker 必须保留权限和凭据安全边界。

## 每批交付清单

- [ ] 有可启动的最小实现，不是空壳。
- [ ] 有源码导航和对应课程链接。
- [ ] 有成功、失败、取消或生命周期边界测试。
- [ ] CI 构建和测试通过。
- [ ] 文档记录已知限制与版本基线。
- [ ] 未实现部分明确标记 Guide/Planned，不夸大成熟度。
