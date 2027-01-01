> Android Modern · 案例 17 · 基础
>
> **内容状态：Guide（讲义已整理）**。是否已实现、运行和测试，请以本案例的实操记录为准。

# 案例 17：大屏、折叠屏与自适应 UI

### 1. 要解决的问题
按型号或横竖屏硬编码，resize 后布局挤压或留白。

### 2. 核心心智模型
WindowSizeClass 描述当前窗口；信息架构决定单栏/双栏；折叠姿态影响布局。

### 3. 分步实施
1. 按窗口宽度分类
2. Compact 单栏
3. Medium/Expanded 双栏
4. 选中 ID 提升到状态层
5. 处理分屏/resize/Insets。

### 4. 核心代码
```kotlin
when (widthClass) {
 COMPACT -> SinglePane(selectedId)
 MEDIUM -> ListDetailPane(selectedId)
 EXPANDED -> ExpandedCatalog(selectedId)
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
手机点商品跳页；平板右侧显示详情；resize 后保留选择。

### 6. 运行与测试验证
多窗口宽度、横竖屏、分屏和连续 resize。

### 7. 常见错误
不要按设备型号决定布局；横屏不等于大屏。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
窗口尺寸为何比设备型号更适合布局判断？

---

---

[上一案例](../16-r8-release-baseline-profiles/README.md) · [下一案例](../18-offline-first-catalog-app/README.md)
