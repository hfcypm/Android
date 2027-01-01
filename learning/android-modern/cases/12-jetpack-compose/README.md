> Android Modern · 案例 12 · 基础
>
> **内容状态：Guide（讲义已整理）**。是否已实现、运行和测试，请以本案例的实操记录为准。

# 案例 12：Compose 声明式 UI

### 1. 要解决的问题
命令式 UI 手动同步文字、进度、可见性，容易不一致。

### 2. 核心心智模型
Composable 描述 UI；状态变化触发重组；重组不是整页无条件重绘。

### 3. 分步实施
1. 创建 Compose Activity/Theme
2. 拆 Screen/组件
3. 状态和回调参数化
4. LazyColumn 稳定 key
5. Preview 覆盖状态。

### 4. 核心代码
```kotlin
@Composable fun ProductCard(item: Product, onClick: () -> Unit) {
 Card(onClick = onClick) { Column(Modifier.padding(16.dp)) { Text(item.title); Text(item.price) } }
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
构建商品列表卡片，支持长标题、深色主题、空态和无障碍。

### 6. 运行与测试验证
Compose UI Test 验证文本和点击；Preview 检查状态。

### 7. 常见错误
Composable 内不要直接请求网络；注意 Modifier 顺序。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
重组与 View invalidate 有何不同？

---

---

[上一案例](../11-workmanager/README.md) · [下一案例](../13-compose-state-effects-navigation/README.md)
