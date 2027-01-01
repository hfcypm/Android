> Android Modern · 案例 19 · 选修
>
> **内容状态：Guide（讲义已整理）**。是否已实现、运行和测试，请以本案例的实操记录为准。

# 案例 19：Kotlin Multiplatform 跨平台边界（选修）

### 1. 要解决的问题
重复规则导致 Android/iOS 行为差异；过度共享 UI 又牺牲平台体验。

### 2. 核心心智模型
commonMain 放平台无关逻辑；androidMain/iosMain 实现平台能力；共享业务不要求共享 UI。

### 3. 分步实施
1. 挑纯模型/计算
2. 抽象时钟等平台能力
3. commonMain 实现规则
4. 平台 source set 实现接口
5. commonTest 验证。

### 4. 核心代码
```kotlin
// commonMain
interface Clock { fun nowMillis(): Long }
class CouponRule(private val clock: Clock) {
 fun isValid(expireAt: Long) = clock.nowMillis() < expireAt
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
共享商品模型、价格和优惠券规则；两端各自提供 Clock，UI 保持原生。

### 6. 运行与测试验证
commonTest 覆盖边界时间，并在 Android/iOS target 运行。

### 7. 常见错误
commonMain 不依赖 android.*；先验证依赖平台支持。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
哪些逻辑适合 commonMain，哪些留在平台层？

---

---

[上一案例](../18-offline-first-catalog-app/README.md) · [下一案例](../20-edge-to-edge-window-insets-predictive-back/README.md)
