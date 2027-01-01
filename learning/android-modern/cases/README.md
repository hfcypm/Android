# Android 现代化开发案例目录

本专题共 **22 个独立案例**。每个案例拥有独立页面，便于阅读、维护和后续扩展。课程以文档为主要学习载体：先阅读完整讲义，再按实操步骤完成练习，最后记录验收结果。

## 学习路径

| 阶段 | 案例 | 学习重点 |
|---|---|---|
| View 与架构基础 | [01–04](./01-view-binding-fragment-lifecycle/README.md) | View Binding、ViewModel、协程、Flow |
| 数据与工程能力 | [05–09](./05-retrofit-okhttp-repository/README.md) | 网络、Room、DataStore、Navigation、Hilt |
| UI 与后台能力 | [10–14](./10-paging3/README.md) | Paging、WorkManager、Compose、互操作 |
| 质量与综合实践 | [15–18](./15-android-testing/README.md) | 测试、Release、性能、大屏、离线优先项目 |
| 跨平台选修 | [19](./19-kotlin-multiplatform/README.md) | Kotlin Multiplatform |
| 平台进阶 | [20–22](./20-edge-to-edge-window-insets-predictive-back/README.md) | Insets/返回手势、Passkeys、Photo Picker |

## 全部案例

- [01 · View Binding 与 Fragment 生命周期（详细讲义）](./01-view-binding-fragment-lifecycle/README.md)
- [02 · ViewModel 与 SavedStateHandle](./02-viewmodel-savedstatehandle/README.md)
- [03 · Coroutines 与结构化并发](./03-coroutines-structured-concurrency/README.md)
- [04 · Flow、StateFlow 与 UDF](./04-flow-stateflow-udf/README.md)
- [05 · Retrofit、OkHttp 与 Repository](./05-retrofit-okhttp-repository/README.md)
- [06 · Room、SQL 与 Migration](./06-room-sql-migration/README.md)
- [07 · DataStore 与缓存策略](./07-datastore-cache/README.md)
- [08 · Navigation、深链与返回栈](./08-navigation-deeplink-backstack/README.md)
- [09 · 依赖注入与 Hilt](./09-dependency-injection-hilt/README.md)
- [10 · Paging 3](./10-paging3/README.md)
- [11 · WorkManager 与后台任务](./11-workmanager/README.md)
- [12 · Compose 声明式 UI](./12-jetpack-compose/README.md)
- [13 · Compose 状态提升、Effect 与导航](./13-compose-state-effects-navigation/README.md)
- [14 · View 与 Compose 渐进互操作](./14-view-compose-interop/README.md)
- [15 · 单元、Flow 与 UI 测试](./15-android-testing/README.md)
- [16 · R8、Release、Baseline Profiles 与性能](./16-r8-release-baseline-profiles/README.md)
- [17 · 大屏、折叠屏与自适应 UI](./17-adaptive-large-screens/README.md)
- [18 · 综合项目：离线优先目录 App](./18-offline-first-catalog-app/README.md)
- [19 · Kotlin Multiplatform 跨平台边界](./19-kotlin-multiplatform/README.md)
- [20 · Edge-to-edge、WindowInsets 与 Predictive Back](./20-edge-to-edge-window-insets-predictive-back/README.md)
- [21 · Credential Manager 与 Passkeys](./21-credential-manager-passkeys/README.md)
- [22 · Photo Picker 与最小权限设计](./22-photo-picker-minimal-permissions/README.md)

## 案例学习闭环

问题背景 → 心智模型 → 旧方案对比 → 分步实现 → 代码理解 → 常见错误 → 测试验证 → 独立练习 → 验收 → 思考题。

每课的目标是让学习者能够解释原理、独立实现并验证，而不是只看过代码或答对选择题。

## 内容成熟度

- **Planned**：仅规划；**Guide**：讲义和教学骨架已整理；**Implemented**：实现代码已存在；**Verified**：有可复现验证证据；**Completed**：学习者完成实操验收。
- 不能仅凭存在代码片段或文档 CI 通过，就升级为 Verified 或 Completed。
