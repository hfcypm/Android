> Android Modern · 案例 14 · 基础
>
> **内容状态：Guide（讲义已整理）**。是否已实现、运行和测试，请以本案例的实操记录为准。

# 案例 14：View 与 Compose 渐进互操作

### 1. 要解决的问题
旧项目担心 Compose 必须整体重写。

### 2. 核心心智模型
ComposeView 把 Compose 放进 View；AndroidView 把 View 放进 Compose；Composition 与宿主生命周期对齐。

### 3. 分步实施
1. 选低风险组件
2. 嵌入 ComposeView
3. 设置销毁策略
4. 注入状态和回调
5. 必要时 AndroidView 包装旧控件
6. 回归主题/insets。

### 4. 核心代码
```kotlin
composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
composeView.setContent { ProductPriceCard(price, onClick) }
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
只迁移详情页价格卡片，保留 Fragment 与 ViewModel。

### 6. 运行与测试验证
旋转、返回、重复创建销毁 Fragment，检查释放。

### 7. 常见错误
View 与 Compose 不要同时维护同一业务状态。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
为什么 ComposeView 要跟随 View 生命周期？

---

---

[上一案例](../13-compose-state-effects-navigation/README.md) · [下一案例](../15-android-testing/README.md)
