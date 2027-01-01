> Android Modern · 案例 16 · 基础
>
> **内容状态：Guide（讲义已整理）**。是否已实现、运行和测试，请以本案例的实操记录为准。

# 案例 16：R8、Release、Baseline Profiles 与性能

### 1. 要解决的问题
只打 Debug 或关闭 minify 无法证明发布包可用。

### 2. 核心心智模型
R8 做收缩/优化/混淆；mapping 还原堆栈；Macrobenchmark 测量；Baseline Profile 优化常用路径。

### 3. 分步实施
1. 建立 Release 变体
2. 记录基线
3. 启用 minify/shrink
4. 精确 keep
5. 归档 mapping
6. 安装 Release 回归
7. 测启动与滚动。

### 4. 核心代码
```kotlin
release {
 isMinifyEnabled = true
 isShrinkResources = true
 proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
增加 Release smoke test；记录包体积与启动 P50/P90。

### 6. 运行与测试验证
assembleRelease、安装、核心流程回归、mapping 归档、性能对比。

### 7. 常见错误
不要全局 keep **；不要只测 Debug；mapping 不可丢。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
mapping 为什么必须与发布版本一一对应？

---

---

[上一案例](../15-android-testing/README.md) · [下一案例](../17-adaptive-large-screens/README.md)
