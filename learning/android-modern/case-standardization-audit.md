# Android Modern 22 Case 标准化差距审计

> 初始差距基线：PR #18 前的 main。当前复核分支基于 PR #19 合并后的 main（`719d537f65f63d12c5a643d491de54c59a7c4d7d`）。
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

## 统一交付复核进度

1. **Batch A — 标准与可审计性**：建立统一标准、差距矩阵，并让文档 CI 校验这两份基线文件。
2. **Batch B — 教学结构补齐**：逐个 Case 补基础/完整实现对照和 Wrong → Fixed；同步 Sample Lab 入口、重置说明。
3. **Batch C — 自动化验证补齐**：优先补 Case 01、14、17、20、22 的可自动化部分；在可用模拟器 CI 中实际执行 Case 12/13。
4. **Batch D — 复核与状态更新**：逐 Case 复核文档、源码、测试和 CI 证据；只对满足门槛的案例标记 Standardized/Verified。

每批以 PR 交付，避免把 22 个案例的教学重构、测试改造和 CI 调整混成无法定位的单次大改。


## 本轮统一标准化状态

本分支将 22 个案例统一补充 Minimum / Complete / Wrong → Fixed 教学章节，并扩展文档校验器覆盖全部 22 个案例。Case 01–04 的对应章节已随 PR #19 合并；Case 05–22 在本分支补齐。文档结构齐全不代表所有工程与设备验收缺口已经消失。

| Case | 当前可证明的自动化/外部验证 | 仍需明确保留的边界 |
|---|---|---|
| 01 | 无专属自动化生命周期测试；手工矩阵 | 后续可补 Fragment View 生命周期自动化测试 |
| 02 | QueryViewModelTest 已核对真实测试名 | 单元测试不模拟系统进程死亡/任务恢复 |
| 03 | Case03ViewModelTest 已核对成功、失败、取消测试 | 未覆盖所有作用域销毁/并发替换场景 |
| 04 | ProductSearchViewModelTest 已核对成功、失败、latest query 测试 | ViewModel 测试不等于 UI 展示测试 |
| 05 | PostsRepositoryTest + MockWebServer（按现有课程记录） | 公共演示 API 非 SLA；需核对完整错误矩阵 |
| 06 | CatalogDatabaseTest / Robolectric 迁移与 DAO 测试 | 当前样例 1→2 不代表所有生产迁移路径 |
| 07 | DataStore 默认值/写入测试（按现有课程记录） | 不代表多进程一致性 |
| 08 | ProductRouteParserTest | example.com 未验证 App Links |
| 09 | Fake Repository ViewModel 测试、Hilt 构建验证 | 构建通过不证明 Scope 设计无泄漏 |
| 10 | Paging 测试覆盖 Fake 数据分页尾部（按现有课程记录） | 不证明真实 cursor API/RemoteMediator |
| 11 | CatalogSyncWorkerTest / TestListenableWorker | 不保证系统精确调度时刻或服务端幂等 |
| 12 | Compose UI 测试源码存在 | 当前 CI 编译 AndroidTest，不代表 connected UI 已执行 |
| 13 | Compose 状态/导航 UI 测试源码存在 | 当前 CI 编译 AndroidTest，不代表 connected UI 已执行 |
| 14 | 手工互操作验证 | 缺少专属自动化生命周期执行证据 |
| 15 | Case15ViewModelTest | Fake 单元测试不等于 UI/E2E |
| 16 | Release 构建与 mapping 检查 | 未执行 Baseline Profile/Macrobenchmark 性能实测 |
| 17 | 手工窗口尺寸矩阵 | 仍需覆盖真实分屏/折叠设备 |
| 18 | Fake 远程快照 + Room 本地数据测试 | 未实现生产 outbox、账号隔离、冲突解决与可靠重试 |
| 19 | Android 共享逻辑测试 | Linux CI 不编译 iOS framework；需 macOS/Xcode |
| 20 | 手工 Insets/返回矩阵 | 示例不包含完整 Predictive Back 进度动画 |
| 21 | 请求输入校验单元测试 | 需要真实 RP 服务端和设备凭据提供方验证 |
| 22 | URI/选择逻辑与设备手工验收 | provider 授权生命周期需设备验证 |

### 本次统一 PR 的验收口径

- 文档校验器必须逐项检查 22 个案例均包含统一教学章节。
- 不为未执行的 UI 测试、未配置的 iOS 构建、未接入的生产服务端或未完成的设备矩阵添加 Verified 标签。
- 只有代码、测试、CI 和必要外部验收证据一致时，才更新案例成熟度；当前统一文档补齐不自动等于 22 个案例全部 Standardized。
