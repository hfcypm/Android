> Android Modern · 案例 11 · 基础
>
> **内容状态：Guide（讲义已整理）**。是否已实现、运行和测试，请以本案例的实操记录为准。

# 案例 11：WorkManager 与后台任务

### 1. 要解决的问题
用 Service/定时器做所有任务，进程死亡后工作丢失。

### 2. 核心心智模型
WorkManager 用于可延迟可靠任务；前台服务用于用户可感知持续任务；AlarmManager 用于精确时刻。

### 3. 分步实施
1. 定义 Worker 输入和幂等键
2. 设约束
3. 选唯一策略
4. 重试退避
5. 调用 Repository
6. 测试断网与重复入队。

### 4. 核心代码
```kotlin
val req = OneTimeWorkRequestBuilder<SyncWorker>()
 .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
 .build()
WorkManager.getInstance(context).enqueueUniqueWork("sync", ExistingWorkPolicy.KEEP, req)
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
离线收藏恢复网络后同步，服务端用 operationId 去重。

### 6. 运行与测试验证
断网入队、恢复网络、重复 enqueue、重启和取消。

### 7. 常见错误
不保证精确执行时刻；Worker 可能重试，写操作必须幂等。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
为什么同步操作必须幂等？

---

---

[上一案例](../10-paging3/README.md) · [下一案例](../12-jetpack-compose/README.md)
