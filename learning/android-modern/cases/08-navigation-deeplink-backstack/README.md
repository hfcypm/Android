> Android Modern · 案例 08 · 基础
>
> **内容状态：Guide（讲义已整理）**。是否已实现、运行和测试，请以本案例的实操记录为准。

# 案例 08：Navigation、深链与返回栈

### 1. 要解决的问题
Bundle 传大对象会膨胀；深链和返回栈处理易错。

### 2. 核心心智模型
导航只传稳定 ID；目标页从 Repository 加载；Deep Link 参数是不可信输入。

### 3. 分步实施
1. 画页面流程
2. 定义类型安全 Route
3. 详情按 ID 加载
4. 配置 App Links
5. 登录后续接操作
6. 测试冷/热启动。

### 4. 核心代码
```kotlin
@Serializable data class ProductRoute(val productId: String)
composable<ProductRoute> { entry ->
 ProductScreen(entry.toRoute<ProductRoute>().productId)
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
分享商品链接；登录后返回详情并继续收藏。

### 6. 运行与测试验证
adb 打开深链；测试未知 ID、非法参数和返回栈。

### 7. 常见错误
不传大型对象；不要相信外部 URI。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
深链为什么传 ID 而不是整个对象？

---

---

[上一案例](../07-datastore-cache/README.md) · [下一案例](../09-dependency-injection-hilt/README.md)
