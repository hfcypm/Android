# 01. Gradle 与 Android 构建体系

> 目标：理解 Gradle 在 Android 工程中的角色，识别核心文件，能够使用 Wrapper 执行和观察常见构建任务。

## 1. Gradle、AGP 和 Kotlin 插件分别是什么

- **Gradle** 是通用构建自动化系统，提供项目模型、任务图、依赖解析、缓存和插件机制。
- **Android Gradle Plugin（AGP）** 是运行在 Gradle 上的 Android 构建插件，负责 Android 变体、资源处理、Manifest 合并、APK/AAB 打包等 Android 专属工作。
- **Kotlin Gradle Plugin（KGP）** 将 Kotlin 编译集成到 Gradle 构建中。
- **Android Studio** 是 IDE；它调用 Gradle Wrapper 执行项目构建，并展示同步和构建结果。

不要把“Gradle 编译 Android”理解为 Gradle 自己实现了所有 Android 编译步骤。Gradle 提供构建框架，插件提供具体能力。

## 2. 一个 Android 工程有哪些关键文件

```text
project/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/gradle-wrapper.properties
├── app/build.gradle.kts
└── core/network/build.gradle.kts
```

| 文件 | 主要职责 |
|---|---|
| settings.gradle.kts | 定义构建边界、项目名称、包含的模块、插件和依赖仓库入口 |
| 根 build.gradle.kts | 根项目级配置，常用于声明插件版本或少量统一约定 |
| 模块 build.gradle.kts | 应用插件、声明模块依赖和模块构建配置 |
| gradle.properties | Gradle 属性、JVM 参数和构建开关 |
| libs.versions.toml | Version Catalog，集中声明依赖和插件别名 |
| gradle-wrapper.properties | 指定项目使用的 Gradle 发行版 |

## 3. Wrapper 为什么重要

团队应提交 Gradle Wrapper 文件，并统一通过它运行：

```bash
./gradlew --version
./gradlew tasks
./gradlew :app:assembleDebug
```

Windows 使用 `gradlew.bat`。Wrapper 固定的是 Gradle 发行版，不会自动固定 JDK、AGP、Android SDK 或依赖仓库状态。它们需要分别治理。

## 4. Project、Plugin、Configuration、Task

- **Gradle Build**：一次构建及其参与的项目。
- **Project**：构建中的一个项目节点，例如根项目或 `:app`。
- **Plugin**：向项目添加约定、扩展、配置和任务的组件。
- **Configuration**：依赖声明和解析所使用的容器/视图，例如 `debugRuntimeClasspath`。
- **Task**：任务图中的工作单元，例如编译、测试、打包和自定义检查。

任务通常通过输入、输出和依赖关系描述工作。不要把 Task 理解为“Gradle 文件中的每一行代码”。

## 5. 第一次观察构建

```bash
./gradlew projects
./gradlew tasks --all
./gradlew :app:tasks --all
./gradlew :app:assembleDebug --dry-run
./gradlew :app:assembleDebug --stacktrace
```

`--dry-run` 用于观察计划执行的任务，不会真正完成任务动作。不同 AGP 版本、模块类型和变体会产生不同任务名称。

## 6. Kotlin DSL 入门示例

根目录：

```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
}
```

模块：

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.example.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.app"
        minSdk = 23
        targetSdk = 35
    }
}
```

版本号仅为示例。实际使用前应核对目标 AGP、Gradle、Kotlin 和 JDK 的兼容要求。

## 7. 配置代码和任务动作不是一回事

```kotlin
tasks.register("hello") {
    group = "learning"
    description = "Print a greeting"
    doLast {
        logger.lifecycle("Hello from Gradle")
    }
}
```

注册任务时的配置代码用于描述任务；`doLast` 中的动作在任务真正执行时运行。更复杂的自定义任务应使用独立 Task 类型和输入输出属性，见第 10 章。

## 8. 常见误区

- 不要认为所有模块的所有任务都会执行；Gradle 只执行目标任务及其依赖任务。
- 不要在构建脚本顶层执行网络请求、扫描整个磁盘或启动外部进程。
- 不要把 Wrapper 版本等同于 JDK 版本。
- 不要在不同机器上随意使用系统 Gradle 替代项目 Wrapper。
- 不要仅凭 Android Studio Sync 成功就认为 Release 构建、测试和签名均正确。

## 9. 实验与验收

1. 在一个 Android 项目中运行 `./gradlew --version`，记录 Gradle 和 JVM 版本。
2. 运行 `./gradlew projects`，画出项目模块树。
3. 运行 `:app:assembleDebug --dry-run`，记录任务链。
4. 添加 `hello` 任务并运行 `:app:hello`。
5. 回答：Gradle、AGP、KGP 和 Android Studio 各自负责什么？

**验收标准：** 能解释工程关键文件职责，能使用 Wrapper，能区分任务配置和任务执行。
