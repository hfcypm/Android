> Android Modern · 案例 23 · 平台政策
>
> **内容状态：Guide（平台政策讲义）**。本文提供 Android 12–16 行为模型与代码审查清单；没有对应 Sample App、真实 FGS service 或设备矩阵，不能标记 Implemented / Verified。

# 案例 23：通知、前台服务与精确闹钟（Android 12–16）

## 0. 学习目标

理解 Android 后台执行不是“想什么时候运行就什么时候运行”。能根据用户可感知性、精确时刻要求、任务是否可延迟和系统政策，选择 WorkManager、Foreground Service（FGS）、AlarmManager 或 User-Initiated Data Transfer Job；能解释 Android 12–16 的关键限制。

## 1. 先按任务语义选 API

| 任务需求 | 首选机制 | 不应这样做 |
|---|---|---|
| 可延迟、需要持久调度、网络/充电约束、失败重试 | WorkManager | 不要求精确开始时间 |
| 用户明确发起、长时间传输且需要系统提供专用用户发起传输体验 | User-Initiated Data Transfer Job（按平台版本与任务条件） | 不把普通后台同步都包装成用户发起传输 |
| 用户正在感知的持续活动，例如导航、录音、通话 | 对应合法类型的 FGS | 不用 FGS 逃避后台限制 |
| 闹钟/日历等核心功能确实需要精确时刻 | AlarmManager exact alarm（满足资格/权限） | 普通提醒或周期同步不要申请 exact alarm |
| 页面可见时短暂工作 | Lifecycle scope / Coroutine | 不必持久化到 WorkManager |

选择顺序：先定义用户体验和时效承诺，再选择 API；不要从“我想要一个 Service”倒推任务类型。

## 2. Android 12–16 政策速览

| 版本 / target 变化 | 主要影响 | 代码审查重点 |
|---|---|---|
| Android 12 / API 31 | 后台启动 FGS 受限制；精确闹钟增加权限/资格要求 | FGS 是否由可见用户操作或允许的豁免触发；普通提醒是否可用 inexact alarm |
| Android 13 / API 33 | POST_NOTIFICATIONS 成为运行时权限 | 是否在有上下文时请求；拒绝后 UI 是否仍能展示任务状态；通知渠道是否合理 |
| Android 14 / target 34+ | FGS 必须声明合法类型与相应权限；启动时需满足类型前置条件 | Manifest、startForeground type、权限和任务实际用途是否一致 |
| Android 15 / target 35+ | dataSync / mediaProcessing 等 FGS 类型增加时限；部分 FGS 不允许由 BOOT_COMPLETED 启动 | 是否处理 service timeout 并及时 stopSelf；是否误用开机广播启动 FGS |
| Android 16 / API 36+ | 从 FGS 启动的 JobScheduler/WorkManager 等后台 Job 仍受 runtime quota 限制 | 不把 FGS 当作绕过 job quota 的容器；用户发起数据传输评估专用 API |

以上是关键变化摘要，不是完整兼容表。每次发布前按 targetSdk、设备 OS、服务类型、豁免条件与 Play 政策核对官方变更文档。

## 3. Foreground Service：类型、权限、启动与超时

FGS 必须对应真实、用户可感知且允许的持续工作。Android 14+ 对 target 34+ 应用要求声明 service type，并声明相应的 FGS permission。启动时传入的类型必须与 manifest 声明一致，且满足该类型的运行时前置条件。

### dataSync 的示意声明

~~~xml
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_SYNC" />

<service
    android:name=".sync.CatalogTransferService"
    android:exported="false"
    android:foregroundServiceType="dataSync" />
~~~

该示例只展示声明形态，不是完整可运行 Service。dataSync 仅适用于符合平台定义的数据上传/下载、备份恢复、导入导出、文件处理等任务；不能把普通定时刷新、无限轮询或任意长任务都归为 dataSync。

### 启动前必须检查

1. 用户是否明确发起/正在感知该任务？
2. 当前启动来源是否允许从后台启动 FGS？
3. Manifest 是否声明准确 type 和权限？
4. 该 type 是否要求额外运行时权限/设备条件？
5. 是否创建 notification channel 并立即提供通知？
6. 是否实现取消、完成、失败和超时后的 stopForeground/stopSelf？
7. 是否能用 WorkManager 或 User-Initiated Data Transfer Job 更合适地完成？

Android 15 对 dataSync 等类型有运行时长限制；超时回调必须及时停止服务。不要依赖 FGS 维持永不结束的后台轮询。

## 4. 通知权限、渠道与进度体验

Android 13+ 对普通非豁免通知引入 POST_NOTIFICATIONS 运行时权限。请求权限不是简单的启动时弹窗：应在用户理解通知价值的功能场景中请求，并处理拒绝、稍后决定和系统设置关闭等状态。

关键规则：
- FGS 启动仍需要提供通知；通知权限拒绝不等于可以不调用 startForeground，也不意味着通知一定出现在普通通知抽屉。
- 每类通知建立清晰的 notification channel，尊重用户对渠道的重要性/关闭设置。
- 长任务进度通知应报告真实进度、明确任务名称，并提供合理的取消/返回入口。
- Android 的 ProgressStyle / Live Update 有适用资格和展示规则；不是设置 ongoing=true 就能获得实时活动展示。
- 通知被拒绝时，应用内仍要提供可见的任务状态和恢复入口。

## 5. AlarmManager：exact alarm 不是普通后台调度器

精确闹钟适合闹钟、日历提醒等核心功能确实依赖准确触发时间的场景。普通同步、内容刷新和非精确提醒优先 WorkManager 或 inexact alarm。

Android 12+ 需要核对 SCHEDULE_EXACT_ALARM / USE_EXACT_ALARM 的权限、用户授权、应用资格和 Play 政策。权限可能被撤销；安排任务前检查能力，权限变化后重新评估。不要为了让普通通知“准一点”而默认请求 exact alarm。

## 6. 代码审查清单

- [ ] 每个 FGS 都有明确且合法的 type。
- [ ] Manifest 权限、启动参数、targetSdk 和运行时前置条件一致。
- [ ] 后台启动入口满足限制，不依赖不可靠广播时机。
- [ ] Android 13+ 通知权限拒绝路径有设计。
- [ ] Android 15 FGS timeout 能正确停止服务。
- [ ] Android 16 Job quota 不会因 FGS 启动而被误认为豁免。
- [ ] 精确闹钟有核心功能依据、权限状态检查和降级路径。
- [ ] WorkManager、FGS、AlarmManager 不被互相滥用。
- [ ] 用户能查看任务状态、取消任务并理解失败原因。

## 7. 测试矩阵

| 场景 | 验证内容 |
|---|---|
| Android 12+ 后台触发 | 非豁免场景启动 FGS 是否被正确阻止/降级 |
| Android 13+ 通知拒绝 | 任务执行与应用内状态反馈是否正确 |
| Android 14+ target 34 | 缺少 FGS type/permission 时能否在测试中发现配置错误 |
| Android 15 target 35 | dataSync timeout、BOOT_COMPLETED 限制与停止逻辑 |
| Android 16 | FGS 启动的 Job 是否仍遵守 quota |
| 精确闹钟权限撤销 | 任务重新安排、降级和用户提示 |
| 任务取消/进程终止 | 是否有持久状态与安全恢复策略 |

平台行为测试需要真实或虚拟设备覆盖；JVM 单元测试只能验证自己的选择逻辑，不能证明系统政策行为。

## 8. Minimum / Complete / Wrong → Fixed

### Minimum
对一个同步任务画出决策树：WorkManager、FGS、AlarmManager 各自适用条件，并写出 target 31/33/34/35/36 的政策检查表。

### Complete
实现测试替身覆盖任务选择、通知拒绝状态、FGS 超时与 exact alarm 权限变化；再用 Android 版本矩阵验证 Manifest、启动入口、通知与取消路径。

### Wrong → Fixed：用 dataSync FGS 做周期后台刷新
**触发：** 产品要求每隔一段时间刷新数据，于是启动 dataSync FGS 并持续运行。**错误：** 把可延迟工作当成用户可感知的持续任务，可能触发系统限制和商店政策问题。**修复：** 改用 WorkManager 的周期/一次性工作与约束；只有用户明确发起且符合条件的长传输才评估 FGS 或 User-Initiated Data Transfer。**防回归：** 代码审查要求说明任务语义、FGS type 依据、通知体验和 Android 版本矩阵。

## 9. 测试与实验

本案例为 Guide，没有对应 Sample Lab 实现。建议先完成任务分类表，再在独立练习工程中按 Android 12、13、14、15、16 分别验证。CI 的 Manifest 静态检查和 JVM 单元测试不能替代设备系统行为测试。

## 10. 官方资料

- [Foreground service types](https://developer.android.com/develop/background-work/services/fgs/service-types)
- [Foreground service changes](https://developer.android.com/develop/background-work/services/fgs/changes)
- [Notification runtime permission](https://developer.android.com/develop/ui/compose/notifications/notification-permission)
- [Live Update notifications](https://developer.android.com/develop/ui/views/notifications/live-update)
- [Exact alarms](https://developer.android.com/develop/background-work/services/alarms)
- [User-initiated data transfer](https://developer.android.com/develop/background-work/background-tasks/uidt)
