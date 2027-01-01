> Android Modern · 案例 19 · 选修
>
> **内容状态：Guide（详细讲义）**。Kotlin Multiplatform 插件与平台支持矩阵持续演进，实施前核对当前 Kotlin 官方文档。

# 案例 19：Kotlin Multiplatform 跨平台边界

## 0. 学习目标

理解 Kotlin Multiplatform（KMP）是共享 Kotlin 代码的工程方式，不意味着必须共享 UI，也不意味着所有平台 API 都能直接放进 commonMain。学会识别可共享业务逻辑、抽象平台能力、配置 source set 和编写 commonTest。

## 1. 什么适合共享

适合：
- 纯 Kotlin 业务规则、校验和计算。
- 数据模型、序列化协议（确认库支持目标平台）。
- Repository 接口与部分数据逻辑。
- 不依赖 Android/iOS UI 的 use case。

通常留在平台层：
- Activity、Fragment、Compose UI / UIKit。
- Android 权限、通知、相机、系统凭据。
- iOS 原生生命周期和平台 SDK。
- 强依赖某个平台 SDK 的实现。

共享代码的价值是减少重复业务规则，不是追求共享比例最大化。

## 2. Source Set 心智模型

~~~text
shared/
  commonMain/      平台无关 API 与业务规则
  commonTest/      共享测试
  androidMain/     Android 实现
  androidUnitTest/ Android 专属测试
  iosMain/         iOS 平台实现
  iosTest/         iOS 专属测试
~~~

具体 source set 名称与层级由 KMP Gradle 插件和目标配置决定。不要假设每个项目都必须有完全相同的目录结构。

## 3. expect / actual 与依赖注入

对于平台差异能力，可用接口注入，也可在确实需要时使用 expect/actual。

~~~kotlin
// commonMain
interface Clock {
    fun nowMillis(): Long
}

class CouponRule(private val clock: Clock) {
    fun isValid(expireAt: Long): Boolean =
        clock.nowMillis() < expireAt
}
~~~

Android 和 iOS 分别提供 Clock 实现。接口注入通常更容易测试，也更容易在不需要编译期平台分支时复用。expect/actual 适合平台实现与 API 形态紧密绑定的场景。

## 4. commonTest

~~~kotlin
class CouponRuleTest {
    @Test
    fun expiresAtBoundaryIsInvalid() {
        val clock = FakeClock(now = 100L)
        val rule = CouponRule(clock)
        assertFalse(rule.isValid(expireAt = 100L))
    }
}
~~~

用 FakeClock 控制时间，避免测试依赖真实系统时钟。共享测试应只使用 commonMain 可用的 API 和测试框架能力。

## 5. 工程迁移策略

1. 从一个纯逻辑模块开始，例如优惠券规则。
2. 抽取公共模型和接口。
3. Android 端先接入 shared module。
4. 在 Android target 跑单元测试。
5. 再配置 iOS target 和平台实现。
6. 对比两端行为一致性。
7. 只有共享逻辑稳定后，再考虑共享网络/存储实现。

不要一开始就把整个 Android app 搬进 KMP。

## 6. 常见错误

- 在 commonMain import android.* 或 UIKit。
- 为共享而共享 UI，牺牲平台体验。
- 未确认第三方库支持 iOS target 就引入。
- 把平台异常和线程模型假设隐藏在 common 代码。
- 直接共享数据库实现，却没有验证平台驱动与迁移策略。
- 只在 Android 测试，不验证 iOS target 编译。

## 7. 验收与练习

- [ ] 能判断哪些代码属于平台无关业务。
- [ ] commonMain 不依赖 Android/iOS 专属 API。
- [ ] 平台能力通过接口或 expect/actual 提供。
- [ ] commonTest 覆盖边界规则。
- [ ] Android 与 iOS target 均能构建（如工程已启用该目标）。

练习：共享商品模型、价格计算和优惠券有效期规则；Android/iOS UI 保持原生。思考：一个业务规则依赖设备当前时区时，应该如何抽象时间与时区？

[上一案例](../18-offline-first-catalog-app/README.md) · [下一案例](../20-edge-to-edge-window-insets-predictive-back/README.md)


## 12. Sample Lab：Kotlin Multiplatform 共享逻辑

案例 Sample 位于 `samples/android-modern/shared-kmp`。commonMain 只包含纯 Kotlin 的 GreetingService；Android app 通过 project dependency 调用它，同时模块配置了 iosArm64 和 iosSimulatorArm64 target。

本示例刻意只共享业务逻辑，不共享 Android View、Activity、Context 或 iOS UI。共享逻辑测试现已放入 `shared-kmp/src/commonTest`；Android app 的 JVM 测试仍可单独验证 Android 消费端。commonTest 是否在当前 Linux workflow 执行，以 CI 中明确运行的 KMP test task 为准，不把源文件存在当作测试通过。iOS target 已配置，但当前 CI 不执行 Apple 平台编译；需要 macOS/Xcode 环境再验证 Native framework 构建。


## 13. 标准化实验：Minimum / Complete / Wrong → Fixed

### Minimum
把纯 Kotlin 业务规则放在 commonMain，通过接口注入平台能力；commonTest 使用 Fake 实现验证边界规则。

### Complete
补齐 Android target 测试、iOS target 编译、平台依赖审查和 source set 边界。commonMain 不得依赖 Android/iOS UI 或平台 SDK；共享比例不是质量指标。

### Wrong → Fixed：在 commonMain 引入 Android API
**触发：** 共享业务模块直接 import android.* 或依赖 Context。**错误：** commonMain 无法在 iOS target 编译，跨平台边界失效。**根因：** 把 KMP 当作把 Android 模块改名，而非多平台 source set 设计。**修复：** 将平台能力抽象为接口或必要时 expect/actual，由 androidMain/iosMain 分别实现。**防回归：** commonTest 验证共享规则；分别构建 Android 与 iOS target。当前 Linux CI 未执行 Apple framework 构建，必须保留 macOS/Xcode 验证缺口说明。

### 测试与实验
入口：shared-kmp 模块。自动化：在具备相应 Kotlin/Gradle target 支持的环境运行 `:shared-kmp:allTests`；该聚合任务可能包含 iOS 测试，需在 macOS/Xcode 环境执行。Android app 的 JVM 测试单独运行。当前 Linux CI 未声称 iOS Native framework 构建通过。手工检查 commonMain 依赖边界。重置：独立运行 shared module tests。
