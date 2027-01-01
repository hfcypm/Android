# 案例 02：Android 多模块工程

**目标：** 把 Gradle 核心概念应用到真实 Android 工程，理解 Application 与 Library 的构建边界。

## 前置知识
完成案例 01；本机安装 JDK 17、Android Studio 和 Android SDK Platform 36。

## 代码位置
- lab/android-app：Android Application。
- lab/core/common：Android Library。
- lab/build-logic/src/main/kotlin/lab.android.application.gradle.kts：Application 约定插件。
- lab/build-logic/src/main/kotlin/lab.android.library.gradle.kts：Library 约定插件。

## 实验步骤
1. 执行 gradle projects，找到两个 Android Project。
2. 执行 gradle :android-app:assembleDebug。
3. 执行 gradle :core:common:testDebugUnitTest。
4. 修改 GreetingMessage，观察 App 对 Library 的编译依赖。
5. 在 Android Studio 的 Gradle 面板中对比 Android Application 和 Android Library 任务。

## 验收
- 能区分 com.android.application 与 com.android.library。
- 能解释 implementation(project(":core:common"))。
- 能找到 APK 输出路径。
- 能解释 Android Library 为什么需要 Android Manifest、资源和变体模型。

**完成后进入：** [案例 03：Build Variants 与 Variant API](../03-variants-artifacts/README.md)。
