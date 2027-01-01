# Android Modern 22 Case 标准化差距审计

> 审计基线：`main`，commit `6dbe5435b5c3b13ab4406370dba3d61043e3287e`（2027-01-01）。
>
> 本表记录的是本轮标准化开始前的证据，不代表已达成统一标准。详细门槛见[统一交付与验收标准](case-standard.md)。

## 总体结论

- 22 个案例均有 Sample 实现或平台演示，且首页存在独立编号入口。
- 现有课程文档包含不少错误提示、实操和验收内容，但尚未统一成可审计的 Wrong → Fixed 结构；不能认定 22 个案例都满足错误演示要求。
- JVM/Robolectric 测试覆盖多个案例；Case 12/13 有 instrumented UI 测试源码，但当前 CI 只编译、不启动模拟器执行。
- Case 01、14、17、20、22 主要依赖手工验收；Case 16 主要依赖 Release 构建与 mapping 检查。
- “有 Sample”不等于完整实现；Case 18、20、21、08、16、19 等均有文档声明的教学边界。

## 逐案例基线

| Case | Sample / 入口 | 自动化验证基线 | 设备/外部依赖边界 | 标准化优先事项 |
|---|---|---|---|---|
| 01 View Binding | 有；Kotlin/Java 入口 | 未列专属自动化测试 | 旋转、切换、列表复用手工验证 | 补可执行生命周期回归测试；Wrong/Fixed 明确化 |
| 02 ViewModel / SavedStateHandle | 有 | JVM 单元测试 | 系统进程恢复需手工场景 | 补错误示例与恢复边界测试 |
| 03 Coroutines | 有 | JVM：成功、失败、取消 | Fake Repository | 补错误取消/吞 CancellationException 示例 |
| 04 Flow / StateFlow / UDF | 有 | JVM：成功、失败、旧查询取消 | Fake Repository | 补错误收集/竞态示例 |
| 05 Retrofit / OkHttp | 有 | JVM + MockWebServer | 公共演示 API 非 SLA | 补超时/错误映射错误示例 |
| 06 Room / Migration | 有 | Robolectric DAO/Flow/Migration | schema 升级路径仍需按生产版本扩展 | 补错误 Migration 示例与回归说明 |
| 07 DataStore | 有 | JVM 测试 | 持久化状态需重置 | 补错误多实例/阻塞读写示例 |
| 08 Navigation / Deep Link | 有 | RouteParser 参数校验 | example.com 仅演示，不是已验证 App Link | 补不可信参数错误示例 |
| 09 Hilt | 有 | Fake Repository / ViewModel 测试 | DI 图由构建验证 | 补作用域/错误绑定示例 |
| 10 Paging 3 | 有 | paging-testing 快照测试 | 假数据源 | 补重复请求/错误 key 示例 |
| 11 WorkManager | 有 | TestListenableWorker 测试 | 系统调度时机不由测试保证 | 补重复任务/约束错误示例 |
| 12 Compose UI | 有 | UI 测试源码存在；CI 仅编译 | 尚未在 CI 模拟器执行 | 增加 connected UI 执行或明确外部验收 |
| 13 Compose State / Effects | 有 | UI 测试源码存在；CI 仅编译 | 尚未在 CI 模拟器执行 | 增加 connected UI 执行或明确外部验收 |
| 14 View / Compose 互操作 | 有 | 无专属自动化执行证据 | 设备手工验收 | 补可测互操作行为与 Wrong/Fixed |
| 15 Android Testing | 有 | JVM 单元测试 | Fake Repository | 补测试反例：共享状态/不稳定测试 |
| 16 R8 / Release | 有 | Release 构建与 mapping 检查 | 不含签名、Baseline Profile 宏基准 | 补 keep rule 失败/修复验证 |
| 17 Adaptive UI | 有 | 未列完整自动化覆盖 | 手机/平板/不同窗口宽度手工验收 | 增加窗口尺寸 UI 测试 |
| 18 Offline First | 有 | Robolectric/Repository 测试 | Fake 远程快照；无生产 outbox/冲突解决 | 补网络失败/缓存覆盖错误示例 |
| 19 Kotlin Multiplatform | 有 | Android JVM 测试共享逻辑 | Linux CI 不编译 iOS framework | 补 commonMain 边界错误示例；注明 macOS 验证 |
| 20 Edge-to-edge / Insets | 有 | 无专属自动化执行证据 | 系统栏、导航模式、返回行为手工验收；无完整 Predictive Back 动画 | 补 Insets/返回回归测试 |
| 21 Credential Manager / Passkeys | 有 | 请求输入校验单元测试 | 需要 RP 服务端与设备凭据提供方 | 补取消/服务端拒绝错误路径；保持服务端验证边界 |
| 22 Photo Picker | 有 | 无专属自动化执行证据 | 选择/取消/URI 权限需设备验收 | 补 URI 读取与取消测试 |

## 当前 CI 能证明什么

Android Modern Sample Lab job 当前执行：
- `gradle :app:testDebugUnitTest`：执行 JVM 单元测试。
- `gradle :app:compileDebugAndroidTestKotlin`：只编译 Android UI 测试源码，不执行测试。
- `gradle :app:assembleDebug :app:assembleRelease`：构建 Debug/Release。
- `gradle :app:lintDebug :app:lintRelease`：执行 Lint。

因此当前 CI 不能证明 Case 12/13 UI 测试在模拟器通过，也不能替代 Case 14/17/20/22 的设备矩阵、Case 19 的 iOS framework 构建或 Case 21 的真实服务端认证。

## 分批实施顺序

1. **Batch A — 标准与可审计性**：建立统一标准、差距矩阵，并让文档 CI 校验这两份基线文件。
2. **Batch B — 教学结构补齐**：逐个 Case 补基础/完整实现对照和 Wrong → Fixed；同步 Sample Lab 入口、重置说明。
3. **Batch C — 自动化验证补齐**：优先补 Case 01、14、17、20、22 的可自动化部分；在可用模拟器 CI 中实际执行 Case 12/13。
4. **Batch D — 复核与状态更新**：逐 Case 复核文档、源码、测试和 CI 证据；只对满足门槛的案例标记 Standardized/Verified。

每批以 PR 交付，避免把 22 个案例的教学重构、测试改造和 CI 调整混成无法定位的单次大改。

## Batch B 进度（本 PR）

| Case | 已补齐内容 | 仍待完成 |
|---|---|---|
| 01 | Minimum/Complete 对照；Binding 生命周期 Wrong → Fixed；明确当前只有手工验收 | 自动化生命周期回归测试（Batch C） |
| 02 | Minimum/Complete 对照；普通 ViewModel 字段丢失状态 Wrong → Fixed；说明单元测试与真实进程恢复边界 | 真实任务恢复验证与更强恢复测试（Batch C） |
| 03 | Minimum/Complete 对照；吞掉 CancellationException Wrong → Fixed；关联成功/失败/取消测试 | 扩展重复请求替换和作用域销毁测试（后续复核） |
| 04 | Minimum/Complete 对照；并发旧请求覆盖新结果 Wrong → Fixed；关联 latest-wins 测试 | 可补 UI 层状态展示测试；当前 ViewModel 测试不等于 UI 测试 |

本批只覆盖 Case 01–04 的教学文档闭环，不把它们标记为 Standardized：Case 01 自动化测试缺口、Case 02 真实恢复边界、各案例更广泛的设备验收仍需后续处理。
