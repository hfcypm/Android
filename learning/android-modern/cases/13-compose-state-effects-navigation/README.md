> Android Modern · 案例 13 · 基础
>
> **内容状态：Guide（讲义已整理）**。是否已实现、运行和测试，请以本案例的实操记录为准。

# 案例 13：Compose 状态提升、Effect 与导航

### 1. 要解决的问题
状态放在 Composable 内会丢失；副作用可能因重组重复执行。

### 2. 核心心智模型
remember 是组合期状态；rememberSaveable 保存轻量 UI 状态；ViewModel 管业务状态；Effect 绑定副作用生命周期。

### 3. 分步实施
1. 拆 stateless UI
2. Route 连接 ViewModel
3. 选状态所有者
4. 选择 Effect
5. 处理一次性导航事件。

### 4. 核心代码
```kotlin
@Composable fun LoginRoute(vm: LoginViewModel = hiltViewModel()) {
 val state by vm.uiState.collectAsStateWithLifecycle()
 LoginScreen(state, onSubmit = vm::submit)
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
登录表单旋转保留输入；重复点击只提交一次；成功只导航一次。

### 6. 运行与测试验证
验证重组不重复请求、Effect key 和恢复状态。

### 7. 常见错误
LaunchedEffect 不是通用事件总线；避免随机 key。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
rememberSaveable 与 ViewModel 保存什么？

---

---

[上一案例](../12-jetpack-compose/README.md) · [下一案例](../14-view-compose-interop/README.md)
