> Android Modern · 案例 11 · 基础
>
> **内容状态：Guide（详细讲义）**。WorkManager API 与测试工具请按工程中 AndroidX Work 版本核对。

# 案例 11：WorkManager 与后台任务

## 0. 学习目标

理解 Android 后台执行并非“开一个 Service 就能一直运行”。学会根据任务是否可延迟、是否必须精确、是否用户可感知来选择 WorkManager、前台服务或 AlarmManager；掌握约束、唯一任务、重试、退避、取消和幂等。

## 1. 先选择正确工具

| 任务 | 适合方案 | 说明 |
|---|---|---|
| 稍后可靠同步、日志上传、可延迟备份 | WorkManager | 系统保证在约束满足后安排执行，不保证精确时刻 |
| 用户正在感知的持续任务 | 前台服务 | 必须显示通知并遵守前台服务类型/平台限制 |
| 精确闹钟、用户明确设置的时刻提醒 | AlarmManager | 精确闹钟有权限与政策限制 |
| 页面可见时短暂工作 | Lifecycle Scope / 协程 | 页面离开时可取消 |

WorkManager 不是即时执行器，也不是替代所有 Service 的万能工具。

## 2. Worker 设计

Worker 应是一个可重试、可重复执行的工作单元。不要把 Activity、Fragment、View 或 Binding 放进 Worker。通过 Hilt Worker / WorkerFactory 或依赖注入工厂提供 Repository。

~~~kotlin
class SyncWorker(
    appContext: Context,
    params: WorkerParameters,
    private val repository: SyncRepository
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val operationId = inputData.getString("operation_id")
            ?: return Result.failure()

        return try {
            repository.syncPending(operationId)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.retry()
        } catch (e: Exception) {
            Result.failure()
        }
    }
}
~~~

上面是构造依赖的教学骨架；实际工程必须配置 WorkerFactory/Hilt integration。不要直接假设 WorkManager 会自动注入任意构造参数。

## 3. 约束与唯一任务

~~~kotlin
val constraints = Constraints.Builder()
    .setRequiredNetworkType(NetworkType.CONNECTED)
    .setRequiresBatteryNotLow(true)
    .build()

val request = OneTimeWorkRequestBuilder<SyncWorker>()
    .setInputData(workDataOf("operation_id" to operationId))
    .setConstraints(constraints)
    .setBackoffCriteria(
        BackoffPolicy.EXPONENTIAL,
        30,
        TimeUnit.SECONDS
    )
    .build()

WorkManager.getInstance(context).enqueueUniqueWork(
    "pending-sync",
    ExistingWorkPolicy.KEEP,
    request
)
~~~

- KEEP：已有同名工作时保留现有任务，避免重复排队。
- REPLACE：取消旧任务并替换为新任务。
- APPEND / APPEND_OR_REPLACE：将新任务追加到已有链，需确认前置失败后的语义。

唯一任务名称要反映业务资源范围，例如用户 ID 或同步类型；不要所有账号共用一个 key 后意外互相覆盖。

## 4. 幂等性是核心

WorkManager 可能重试任务，系统也可能在任务执行过程中终止进程。不能假设 doWork 只执行一次。

对服务端写操作：
- 生成稳定 operationId。
- 服务端对同一 operationId 去重。
- 客户端保存待同步操作状态。
- 成功后标记完成；失败可重试。
- 同步逻辑应能安全重复执行。

如果一次“收藏商品”重复发送两次就产生两条记录，说明业务 API 缺少幂等设计，不能靠 WorkManager 解决。

## 5. 观察任务状态

可通过 WorkManager 的 LiveData/Flow 查询 WorkInfo，展示排队、运行、成功、失败或取消。任务状态是执行状态，不等于业务同步数据本身；真正数据仍应由 Repository/数据库管理。

## 6. 常见错误

- 认为 enqueue 后马上执行。
- 使用 Worker 做精确到秒的提醒。
- Worker 依赖 Activity 或 UI 对象。
- 没有唯一任务策略，重复排队。
- 写操作不幂等，重试造成重复业务。
- 把所有异常都 Result.retry，永久错误也无限重试。
- 只在内存保存待同步任务，进程死亡后丢失。
- 忽略前台服务与后台执行的平台限制。

## 7. 测试与实操

1. 实现一个网络约束同步 Worker。
2. 无网络时入队，恢复网络后观察执行。
3. 连续 enqueue 同名任务，验证 KEEP/REPLACE 行为。
4. 模拟 IOException 返回 retry，验证退避策略。
5. 模拟业务校验错误，返回 failure 而非无限重试。
6. 使用 WorkManager Test 库测试 Worker 结果、输入和约束。
7. 重启应用，检查任务仍由 WorkManager 管理。

## 8. Java 项目迁移

WorkManager 提供 Java API。旧项目可先把一项可靠后台同步从 Service/自建线程迁移为 Worker，保留现有 Repository。迁移前确认任务是否真的可延迟；用户可感知的持续任务不能简单替换成普通 Worker。

## 9. 验收与练习

- [ ] 能解释 WorkManager、前台服务、AlarmManager 的适用边界。
- [ ] 能配置约束和唯一任务。
- [ ] 能解释为什么 Worker 可能重试。
- [ ] 服务端写操作具备幂等键。
- [ ] 能区分可重试错误与永久业务错误。
- [ ] 有 Worker 单元测试和断网恢复验证。

练习：实现离线收藏同步，网络恢复后上传待办操作，服务端按 operationId 去重。思考：如果用户登出后旧账号的 Worker 仍在队列中，如何避免使用新账号凭据同步旧账号数据？

[上一案例](../10-paging3/README.md) · [下一案例](../12-jetpack-compose/README.md)


## 12. Sample Lab：WorkManager 唯一后台任务实战

首页点击 `11 Work`，再点击 Enqueue catalog sync。示例创建 OneTimeWorkRequest，并通过 `enqueueUniqueWork(..., ExistingWorkPolicy.KEEP, ...)` 避免重复排队同名同步任务。

源码阅读顺序：
1. `CatalogSyncWorker.kt`：CoroutineWorker 执行可挂起工作，并返回 outputData。
2. `Case11ViewModel.kt`：通过 WorkManager enqueue unique work。
3. `Case11Fragment.kt`：观察 WorkInfo 状态并显示结果。
4. `CatalogSyncWorkerTest.kt`：使用 TestListenableWorkerBuilder 验证输入和输出。

### 12.1 运行验收

- 点击 Enqueue catalog sync。
- 观察 Queued → Running → Succeeded。
- 成功后页面显示 Synced catalog-demo。
- 快速重复点击时，KEEP 策略不会为同一个 unique work name 重复创建并行任务。
- 执行 `gradle :app:testDebugUnitTest` 验证 Worker 输入/输出。

### 12.2 适用边界

WorkManager 适合需要可靠调度、可延迟、可约束和可重试的持久后台任务，不是精确闹钟，也不保证立即执行。生产同步应设计幂等、网络约束、退避重试和账号隔离；不要把短暂 UI 请求全部塞进 WorkManager。


## 13. 标准化实验：Minimum / Complete / Wrong → Fixed

### Minimum
创建 CoroutineWorker，读取必要 inputData，调用 Repository 并返回 success/retry/failure；通过 unique work name 避免重复排队。

### Complete
补齐网络约束、退避、取消传播、幂等 operationId、账号隔离与 WorkInfo 状态观察。Worker 不持有 Activity/Fragment/View。

### Wrong → Fixed：把所有异常都无限重试
**触发：** 服务端返回永久业务错误或输入缺失。**错误：** Worker 一直 retry，造成无意义后台执行。**根因：** 未区分瞬时故障与永久错误。**修复：** IOException 等可恢复故障按策略 retry；无效输入/永久业务错误返回 failure；取消继续抛出 CancellationException。**防回归：** TestListenableWorkerBuilder 分别验证成功、缺失输入、可重试异常和永久失败。

### 测试与实验
入口：Sample Lab「11 Work」。自动化：CatalogSyncWorkerTest，JVM Worker 测试；执行 gradle :app:testDebugUnitTest。手工重复 enqueue，观察 KEEP 和 WorkInfo 状态。重置：取消 unique work 或重新安装测试应用。测试不保证系统在精确时刻执行，也不验证生产服务端幂等。
