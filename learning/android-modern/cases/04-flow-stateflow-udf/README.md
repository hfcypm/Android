> Android Modern · 案例 04 · 基础
>
> **内容状态：Guide（讲义已整理）**。是否已实现、运行和测试，请以本案例的实操记录为准。

# 案例 04：Flow、StateFlow 与 UDF

### 1. 要解决的问题
多个 LiveData/回调互相改状态，页面容易不一致。

### 2. 核心心智模型
Flow 是异步流；StateFlow 有当前值；UDF 是状态向下、事件向上。

### 3. 分步实施
1. 定义不可变 UiState
2. Repository 暴露 Flow
3. ViewModel map/combine/stateIn
4. UI 生命周期收集
5. 事件回传 ViewModel。

### 4. 核心代码
```kotlin
data class SearchState(val items: List<Product> = emptyList())
val state = repo.observe().map(::SearchState)
 .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchState())
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
实现 300ms 防抖搜索，旧请求不能覆盖新结果。

### 6. 运行与测试验证
验证初始、加载、成功、错误及快速输入。

### 7. 常见错误
StateFlow 会重放当前值；一次性事件不要误当状态。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
StateFlow 和普通 Flow 的关键区别？

---

---

[上一案例](../03-coroutines-structured-concurrency/README.md) · [下一案例](../05-retrofit-okhttp-repository/README.md)
