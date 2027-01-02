# Android 现代化开发案例目录

本专题共 **24 个课程案例**：01–22 有对应 Sample 实现或平台演示；23–24 是新增 Guide 课程，暂不包含 Sample 实现。每个案例都是一篇独立课程文档，按编号循序渐进。课程以文档为主：先理解问题和原理，再阅读完整代码，最后按步骤实操、测试和验收。

## 学习路径

| 阶段 | 案例 | 学习重点 |
|---|---|---|
| View 与架构基础 | 01–04 | View Binding、ViewModel、协程、Flow、UDF 与 UiState |
| 数据与工程能力 | 05–09 | Retrofit、Room、DataStore、Navigation、Hilt |
| UI 与后台能力 | 10–14 | Paging、WorkManager、Compose、状态管理、View/Compose 互操作 |
| 质量与综合实践 | 15–18 | 自动化测试、R8/Release、性能、自适应 UI、离线优先项目 |
| 跨平台选修 | 19 | Kotlin Multiplatform |
| 平台进阶 | 20–23 | Edge-to-edge/Insets/Predictive Back、Passkeys、Photo Picker、后台/通知政策 |
| Compose 生产实践 | 24 | Compose 稳定性、性能诊断、Material 3 自适应骨架 |

## 可运行代码状态

目前仓库提供案例 01–22 的 Sample 实现或平台演示；案例 23–24 为 Guide-only 课程，不声称有 Sample。入口、构建命令和测试说明见[可运行案例实验室](../sample-lab.md)。CI 与设备验收尚需按[实验室记录](../sample-lab.md)确认；不要把代码存在或文档构建通过误认为所有平台行为均已 Verified。

## 全部案例

### 第一阶段：基础架构

1. [View Binding 与 Fragment 生命周期](./01-view-binding-fragment-lifecycle/README.md)
2. [ViewModel 与 SavedStateHandle](./02-viewmodel-savedstatehandle/README.md)
3. [Coroutines 与结构化并发](./03-coroutines-structured-concurrency/README.md)
4. [Flow、StateFlow 与 UDF](./04-flow-stateflow-udf/README.md)

### 第二阶段：数据与工程能力

5. [Retrofit、OkHttp 与 Repository](./05-retrofit-okhttp-repository/README.md)
6. [Room、SQL 与 Migration](./06-room-sql-migration/README.md)
7. [DataStore 与缓存策略](./07-datastore-cache/README.md)
8. [Navigation、深链与返回栈](./08-navigation-deeplink-backstack/README.md)
9. [依赖注入与 Hilt](./09-dependency-injection-hilt/README.md)

### 第三阶段：UI 与后台能力

10. [Paging 3](./10-paging3/README.md)
11. [WorkManager 与后台任务](./11-workmanager/README.md)
12. [Compose 声明式 UI](./12-jetpack-compose/README.md)
13. [Compose 状态提升、Effect 与导航](./13-compose-state-effects-navigation/README.md)
14. [View 与 Compose 渐进互操作](./14-view-compose-interop/README.md)

### 第四阶段：质量与综合实践

15. [单元、Flow 与 UI 测试](./15-android-testing/README.md)
16. [R8、Release、Baseline Profiles 与性能](./16-r8-release-baseline-profiles/README.md)
17. [大屏、折叠屏与自适应 UI](./17-adaptive-large-screens/README.md)
18. [综合项目：离线优先目录 App](./18-offline-first-catalog-app/README.md)

### 第五阶段：跨平台与平台进阶

19. [Kotlin Multiplatform 跨平台边界（选修）](./19-kotlin-multiplatform/README.md)
20. [Edge-to-edge、WindowInsets 与 Predictive Back](./20-edge-to-edge-window-insets-predictive-back/README.md)
21. [Credential Manager 与 Passkeys](./21-credential-manager-passkeys/README.md)
22. [Photo Picker 与最小权限设计](./22-photo-picker-minimal-permissions/README.md)
23. [通知、前台服务与精确闹钟（Android 12–16）](./23-background-notification-platform-policy/README.md)
24. [Compose 性能稳定性与 Material 3 自适应骨架](./24-compose-performance-adaptive/README.md)

## 每课统一学习闭环

问题背景 → 心智模型 → 旧方案对比 → 分步实现 → 代码理解 → 常见错误 → 测试验证 → 独立练习 → 验收 → 思考题。

建议先顺序学习 01–04，再进入数据层。案例 04 的 UDF/UiState 是后续 Compose 和复杂页面状态管理的重要基础，但不要求在案例 01 提前掌握。

## 内容成熟度

- **Planned**：仅规划。
- **Guide**：详细讲义与教学代码示例已整理。
- **Implemented**：对应实现代码已存在仓库。
- **Verified**：有明确环境和可复现验证证据。
- **Completed**：学习者独立完成实操并通过验收。

不能仅凭文档 CI 通过或存在代码片段，就升级为 Implemented、Verified 或 Completed。
