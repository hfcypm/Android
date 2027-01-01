> Android Modern · 案例 01 · 基础
>
> **内容状态：Guide（讲义已整理）**。是否已实现、运行和测试，请以本案例的实操记录为准。

# 案例 01：View Binding 与 Fragment 生命周期

### 1. 要解决的问题
Fragment 的 View 会销毁重建，Fragment 实例可能仍留在返回栈。

### 2. 核心心智模型
Binding 只在 onCreateView 到 onDestroyView 有效；ViewModel 不持有 View。

### 3. 分步实施
1. 启用 viewBinding
2. inflate binding
3. onViewCreated 绑定事件
4. onDestroyView 清空
5. 旋转和返回栈反复验证。

### 4. 核心代码
```kotlin
private var _binding: FragmentProductBinding? = null
private val binding get() = checkNotNull(_binding)
override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
 _binding = FragmentProductBinding.inflate(i, c, false); return binding.root
}
override fun onDestroyView() { _binding = null; super.onDestroyView() }
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
增加 loading/empty/error 状态；反复进出页面。

### 6. 运行与测试验证
旋转、返回、快速切换；检查旧 View 引用和重复监听。

### 7. 常见错误
不要在 onCreate 访问 binding；不要将 binding 放 ViewModel。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
View 销毁但 Fragment 仍存在时为什么不能用 binding？

---

---

[专题入口](../../README.md) · [下一案例](../02-viewmodel-savedstatehandle/README.md)
