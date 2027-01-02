# Android Modern 24 Case 技术深度审查与整改审计

> 基线：PR #20 合并后的 main（本分支起点：`518fd0d1d8f3b91bec10ba64af6e1408bd3d5f79`）。
>
> 本文件记录源码核对、真实修复、自动化验证和仍需外部条件的边界。不能把文档章节齐全、测试源码存在或 CI 编译成功等同于设备/生产验证通过。

## 总结

本轮将检查重点从“文档结构一致”提升到“讲义—Sample—测试—CI 证据一致”：

- 新增 [24 个课程案例技术深度讲解与代码审查手册](technical-deep-dive.md)，逐案例解释核心机制、执行链路、错误模式、生产边界和练习。
- 修复 Case 06/18 数据库持久化隔离：两者可复用 Entity/DAO 类型，但 Case 18 使用独立数据库文件。
- 修复 Case 18 刷新流程：Room transaction 原子替换完整快照；远程 fetch 失败不会先清空旧缓存；增加 Loading/Success/Error 状态与 Reset。
- 修复 Case 17：选择状态使用稳定 ID + rememberSaveable；窄屏实现列表/详情切换，宽屏显示双栏。
- 修复 Case 21：请求输入必须是 JSON object，且 challenge/rpId 为非空字符串；这仍是结构校验，不是 WebAuthn 服务端验签。
- 修复 Case 22：增加 content URI + image MIME 校验、清除选择入口和 Robolectric 测试。
- Case 07 增加 DataStore Reset 入口。
- Case 11 增加确定性 retry/failure 分支及测试。
- Case 09 测试命名改为准确表达 Fake Repository ViewModel 测试，不冒充 Hilt 图集成测试。
- Case 19 增加 commonTest 测试与 iOS Framework 声明；CI 增加 macOS iOS Simulator test/framework job。
- CI 增加 Android Emulator 执行 Compose UI tests，不再只编译 AndroidTest 源码。

## 逐案例审查结果

| Case | 核心审查重点 | 本轮整改/当前证据 | 仍保留的边界 |
|---|---|---|---|
| 01 View Binding | Fragment 与 View 生命周期、Binding、ViewHolder 复用 | 文档深度讲解补充执行链路与常见泄漏错误 | 仍需设备/FragmentScenario 生命周期测试 |
| 02 ViewModel / SavedStateHandle | 配置变化、进程回收、持久化边界 | 文档补充四种恢复场景与最小状态原则 | JVM 测试不模拟完整系统进程回收 |
| 03 Coroutines | Job 父子关系、取消、异常传播 | 文档补充 scope/dispatcher/取消边界 | 需按业务补更多并发失败测试 |
| 04 Flow / StateFlow | 冷热流、stateIn、latest、事件重放 | 文档补充状态与一次性事件区别 | UI 事件语义仍需按实际产品场景测试 |
| 05 Retrofit / OkHttp | DTO/Domain、Converter、HTTP/IO/解析错误 | 明确 Sample 使用 Gson；深度讲解区分错误类型 | Sample 仍未实现完整生产错误模型/认证刷新 |
| 06 Room / Migration | Schema 版本、事务、历史升级路径 | 讲义明确当前使用 Robolectric 自建 v1 DB 迁移，不是 MigrationTestHelper | 当前示例覆盖 1→2，不等于生产所有历史版本 |
| 07 DataStore | 单实例、事务、默认值、重置 | 增加 Reset preference 按钮与 Repository reset | 仍需按需补 SharedPreferences migration/Proto 对照 |
| 08 Navigation | Deep Link 外部输入、back stack、App Links | 深度讲解明确 example.com 仅演示；参数校验不等于域名验证 | Digital Asset Links 真实域名配置未提供 |
| 09 Hilt | Component、Scope、@Binds/@Provides | 测试命名修正；文档说明 Fake ViewModel test 与 Hilt graph test 不同 | 当前没有独立 Hilt test component / override binding 集成测试 |
| 10 Paging 3 | key、末页、LoadState、RemoteMediator | 补充 Offset/Cursor/RemoteMediator 讲解 | 当前是 Fake PagingSource，不是生产分页 API |
| 11 WorkManager | Retry/Failure/取消/唯一任务策略 | Worker 增加可控 Retry 分支；测试覆盖成功、缺参 Failure、Retry | 系统实际调度时机与服务端幂等仍需真实集成 |
| 12 Compose | 重组、状态提升、key、Modifier、副作用 | 深度讲解补充；CI 增加 emulator connected UI tests | 以新 CI run 实际结果为准，仍非全设备矩阵 |
| 13 Compose Effects | Effect key、取消、DisposableEffect、SideEffect | 深度讲解补充；CI 增加 emulator connected UI tests | 以新 CI run 实际结果为准，需进一步扩展 Effect key 专项测试 |
| 14 View/Compose Interop | Composition 与 View 生命周期、factory/update | 深度讲解补充 | 尚无专属自动化生命周期测试；需设备矩阵 |
| 15 Android Testing | 测试分层、Fake、虚拟时间、隔离 | 深度讲解补充测试层级与术语 | 当前案例仅演示部分测试策略，不代表全项目测试平台 |
| 16 R8/Release | Keep rules、mapping、性能实测 | 深度讲解补充 Release 与 mapping 还原边界 | 未执行 Macrobenchmark/Baseline Profile 性能测量 |
| 17 Adaptive UI | 窗口空间、稳定 ID、窄屏导航/宽屏双栏 | 使用 rememberSaveable；增加真正 compact list/detail 状态切换 | 600dp 是教学断点；未做 Window Size Class/折叠设备矩阵 |
| 18 Offline First | Source of Truth、原子快照、失败保留缓存、重置 | 独立 DB；Room transaction；Refresh Error；Reset；测试覆盖快照、失败保留、清空 | 远程端仍为 Fake；无生产 outbox、账号隔离、幂等服务端与冲突解决 |
| 19 KMP | commonMain/commonTest、平台 targets、Framework | 新增 commonTest；声明 iOS static Framework；CI 增加 macOS iOS Simulator test/link job | 需新 CI run 实际通过；没有 iOS App UI/发布链路 |
| 20 Insets/Predictive Back | Insets 消费、IME、安全区域、Back 进度 | 深度讲解明确 BackHandler 关闭 Dialog 不等于完整预测返回动画 | 仍需真机系统导航模式/IME/手势动画验收 |
| 21 Passkeys | JSON shape、challenge、RP ID、origin、签名验证 | Validator 现在检查 JSON object 与非空 string challenge/rpId；增加非法 JSON/字段缺失测试 | 客户端不验签；无 RP 服务端与真实 Provider 端到端验证 |
| 22 Photo Picker | Content URI、MIME、取消、最小权限 | 新增 URI/MIME validator、Robolectric tests、Clear selection | 未做所有 Provider 的持久授权、真实流读取和后台上传测试 |

## 本轮修复的关键代码

### Case 06 / 18 数据库隔离
- Case 06：`android-modern-catalog.db`
- Case 18：`android-modern-case18-offline.db`
- DAO/Entity 类型复用不等于共享数据库实例/文件。案例实验数据不再互相影响。

### Case 18 刷新一致性
- 先取远端快照，再开启 Room transaction。
- 事务内清除旧快照并写入新快照。
- fetch 失败时不执行清库，旧缓存继续可读。
- UI 分别观察 Room Flow 与刷新状态。
- 当前远端 fetch 是 Fake，不能将其描述为真实网络同步。

### Case 17 状态恢复
- 以稳定商品 ID 保存选择，不持有整个 UI 对象。
- rememberSaveable 保留选择和紧凑详情显示状态。
- 窄屏列表/详情切换，宽屏双栏。
- 600dp 仅为教学断点，不等同完整 Window Size Class。

### Case 21 请求校验
- JSON 必须为对象。
- challenge 与 rpId 必须是非空字符串。
- 不修改服务器原始 request JSON。
- 该验证不代表服务端 challenge/signature/RP ID/origin 验证。

### Case 22 Picker
- 只接受 content scheme + image MIME。
- 取消/null/错误 MIME 不崩溃。
- UI 提供清除选择。
- 不申请 READ_MEDIA_IMAGES/READ_EXTERNAL_STORAGE。

## CI 验收口径

本分支新增/调整的 CI 目标：

1. 文档 validator 检查 24 个课程 Case（其中 23–24 为 Guide-only）与 22 个 Sample、关键 Sample/test 文件。
2. JVM：`gradle :app:testDebugUnitTest`。
3. Android UI：通过 Android Emulator 执行 `gradle :app:connectedDebugAndroidTest`，不再仅编译 AndroidTest。
4. Debug/Release：`assembleDebug`、`assembleRelease`。
5. Lint：`lintDebug`、`lintRelease`。
6. macOS：执行 KMP `iosSimulatorArm64Test` 与 `linkDebugFrameworkIosSimulatorArm64`。

必须以 PR head 对应的最新 GitHub Actions 运行结果为准。工作流仍在运行时不能宣称通过；失败时读取失败 job 日志并修复后再检查。

## 未宣称已完成的事情

- Case 09 Hilt 依赖图替换绑定集成测试。
- Case 14 View/Compose 生命周期自动化矩阵。
- Case 16 Baseline Profile/Macrobenchmark 性能测量。
- Case 17 Window Size Class 与折叠设备完整矩阵。
- Case 18 真实 outbox/账号隔离/服务端幂等/冲突解决。
- Case 20 完整 Predictive Back 进度动画。
- Case 21 RP 服务端注册/认证闭环。
- Case 22 URI 长期授权、真实文件流读取和后台上传。

这些属于当前 Sample 明确保留的后续生产化/平台验证边界，不得因 PR 合并或 CI 绿色而自动标记 Verified/Completed。


## 新增 Guide-only 案例（23–24）

| Case | 核心审查重点 | 当前内容状态 | 未完成/不声称的事项 |
|---|---|---|---|
| 23 | Android 12–16 通知运行时权限、FGS 类型/权限/启动限制/时限、exact alarm 资格、Android 16 Job quota | Guide：平台政策矩阵、任务 API 选择、FGS manifest 示意、通知/闹钟边界、测试矩阵与官方链接 | 无 Sample Service、无真实通知权限流程、无 Android 12–16 设备矩阵；不能标记 Implemented/Verified |
| 24 | Strong Skipping、稳定性推断、Lazy key/contentType、derivedStateOf、Effect key、Material 3 Adaptive scaffold、Semantics | Guide：诊断流程、代码示意、App shell/feature 边界、可访问性与性能验收清单 | 无新增 Sample、无 Macrobenchmark 数据、无多窗口截图基线；不能宣称性能优化已完成 |

Case 23–24 是对现有 22 个案例主线的加深，不改变 Case 01–22 的 Sample 实现成熟度。文档构建通过只证明链接/结构与 Markdown 可构建，不证明系统政策、Compose 性能或设备适配已经实测。
