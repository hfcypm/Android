> Android Modern · 案例 10 · 基础
>
> **内容状态：Guide（讲义已整理）**。是否已实现、运行和测试，请以本案例的实操记录为准。

# 案例 10：Paging 3

### 1. 要解决的问题
手写滚动监听或全量加载造成内存和分页边界问题。

### 2. 核心心智模型
PagingSource 加载页；Pager 生成 PagingData；RemoteMediator 协调远端与本地；LoadState 驱动 UI。

### 3. 分步实施
1. 确认分页协议
2. 实现 load/nextKey
3. Repository 返回 Pager.flow
4. cachedIn
5. UI 展示刷新/追加/重试
6. 进阶 RemoteMediator。

### 4. 核心代码
```kotlin
val flow = Pager(PagingConfig(pageSize = 20)) {
 ProductPagingSource(api)
}.flow.cachedIn(viewModelScope)
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
覆盖空页、最后一页、重复数据、游标失效。

### 6. 运行与测试验证
测试 nextKey、刷新和追加错误。

### 7. 常见错误
不要把 PagingData 转完整 List。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
PagingSource 与 RemoteMediator 分别负责什么？

---

---

[上一案例](../09-dependency-injection-hilt/README.md) · [下一案例](../11-workmanager/README.md)
