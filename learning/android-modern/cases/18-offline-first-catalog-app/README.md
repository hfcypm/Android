> Android Modern · 案例 18 · 综合
>
> **内容状态：Guide（讲义已整理）**。是否已实现、运行和测试，请以本案例的实操记录为准。

# 案例 18：综合项目：离线优先目录 App

### 1. 要解决的问题
单体页面混合网络、数据库和 UI；断网无法展示或编辑。

### 2. 核心心智模型
feature/core 分层；Repository 统一本地/远程；Room 是本地读模型；WorkManager 同步待办。

### 3. 分步实施
1. 写需求
2. 建最小模块
3. 先做 Room 本地列表
4. 接 Retrofit
5. 定义离线操作和幂等键
6. 接 ViewModel/Compose/Hilt/Paging/WorkManager
7. 补测试/R8。

### 4. 核心代码
```kotlin
app/
core:model/ core:network/ core:database/ core:datastore/
data:repository/
feature:home/ feature:detail/ feature:favorites/
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
实现离线收藏、恢复同步和冲突策略；明确版本号或 last-write-wins。

### 6. 运行与测试验证
首次联网、断网重启、离线编辑、恢复网络、重复同步和 Release 安装。

### 7. 常见错误
不要拆过多模块；feature 不依赖其他 feature 内部实现；Worker 不是数据源。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
离线优先为什么通常让 UI 观察 Room？

---

---

[上一案例](../17-adaptive-large-screens/README.md) · [下一案例](../19-kotlin-multiplatform/README.md)
