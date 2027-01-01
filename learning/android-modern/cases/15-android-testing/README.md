> Android Modern · 案例 15 · 基础
>
> **内容状态：Guide（讲义已整理）**。是否已实现、运行和测试，请以本案例的实操记录为准。

# 案例 15：单元、Flow 与 UI 测试

### 1. 要解决的问题
手工点测和真实网络/sleep 导致慢且不稳定。

### 2. 核心心智模型
单元测试验证规则；集成测试验证组件协作；UI 测试验证用户行为；优先 Fake 边界依赖。

### 3. 分步实施
1. 测 mapper/use case
2. Fake Repository 测 ViewModel
3. runTest 控时
4. 测试 Flow
5. Room 内存库测 DAO
6. Compose/Espresso 测关键路径。

### 4. 核心代码
```kotlin
@Test fun loadSuccess() = runTest {
 val vm = ProductViewModel(FakeRepository())
 vm.load(); advanceUntilIdle()
 assertEquals(expected, vm.uiState.value.products)
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
搜索覆盖成功、空态、失败、重试和旧请求取消。

### 6. 运行与测试验证
CI 连续运行稳定；不依赖真实网络和固定 sleep。

### 7. 常见错误
避免 Thread.sleep；不要只验证私有方法调用次数。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
Fake Repository 为什么比大量 Mock 更稳定？

---

---

[上一案例](../14-view-compose-interop/README.md) · [下一案例](../16-r8-release-baseline-profiles/README.md)
