# 案例 03：Build Variants 与 Variant API

**目标：** 理解 Build Type、Product Flavor 和 Variant 的组合关系，并通过 AGP 公共 Variant API 为每个变体注册任务。

## 前置知识
完成案例 02；了解 Android Manifest、资源目录和 Gradle Task。

## 核心概念
- Build Type 描述 Debug / Release 等构建类型。
- Product Flavor 描述 Free / Pro 等产品维度。
- Variant 是 Flavor 与 Build Type 的组合，例如 freeDebug、proRelease。
- androidComponents.onVariants 是 AGP 提供的变体生命周期 API；不要通过遍历内部任务名来猜测变体。

## 代码位置
- lab/build-logic/src/main/kotlin/lab.android.application.gradle.kts：声明 tier 维度、free/pro flavors 和 debug/release。
- lab/build-logic/src/main/kotlin/lab/gradle/PrintVariantInfoTask.kt：使用 Provider 属性接收变体信息。
- lab/android-app/src/free、lab/android-app/src/pro：Flavor 专属资源。

## 实验步骤
1. 执行 gradle :android-app:tasks --all，找到生成的变体任务。
2. 执行 gradle :android-app:assembleFreeDebug。
3. 执行 gradle :android-app:assembleProDebug。
4. 执行 gradle :android-app:printFreeDebugVariantInfo 和 gradle :android-app:printProReleaseVariantInfo。
5. 修改 Free / Pro 的应用名称资源，比较两个 APK 的差异。

## 验收
- 能说出当前工程有哪四个主要 Variant。
- 能解释 Flavor 与 Build Type 的职责差异。
- 能解释为什么使用 Variant API，而不是依赖 AGP 内部实现。
- 能找到 Free / Pro APK 的输出位置。

**完成后进入：** [案例 04：测试、Lint、R8 与 Release](../04-quality-r8-release/README.md)。
