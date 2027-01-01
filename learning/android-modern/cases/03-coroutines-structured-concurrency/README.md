> Android Modern · 案例 03 · 基础
>
> **内容状态：Guide（讲义已整理）**。是否已实现、运行和测试，请以本案例的实操记录为准。

# 案例 03：Coroutines 与结构化并发

### 1. 要解决的问题
Thread/Handler 和回调嵌套使取消与错误传播复杂。

### 2. 核心心智模型
协程是任务不是线程；Dispatcher 决定执行上下文；父子 Job 构成结构化并发。

### 3. 分步实施
1. Repository 暴露 suspend
2. ViewModel 用 viewModelScope
3. IO 切换上下文
4. 并行任务用 coroutineScope
5. runTest 验证取消。

### 4. 核心代码
```kotlin
fun load() = viewModelScope.launch {
 try { _state.value = UiState.Success(withContext(Dispatchers.IO) { repo.load() }) }
 catch (e: CancellationException) { throw e }
 catch (e: Exception) { _state.value = UiState.Error(e) }
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
并行加载用户资料和推荐列表，定义部分失败策略。

### 6. 运行与测试验证
模拟延迟、异常、离开页面时取消。

### 7. 常见错误
不要 GlobalScope；不要吞 CancellationException；不要 Thread.sleep。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
Dispatcher.IO 是否意味着协程就是线程？

---

---

[上一案例](../02-viewmodel-savedstatehandle/README.md) · [下一案例](../04-flow-stateflow-udf/README.md)
