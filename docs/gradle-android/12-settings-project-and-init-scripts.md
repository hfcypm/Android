# 12. Settings、Project、Init Script 与构建隔离

> 目标：理解 Gradle 的构建边界和项目模型，避免大型工程中跨项目配置造成的耦合。

## 1. Gradle Build 与 Project 的关系

一个 Gradle Build 由 Settings 定义项目结构。每个被包含的模块是一个 Project。根项目只是其中一个 Project，不等于整个 Gradle 系统。Composite Build 可以把多个独立 Build 组合起来。

## 2. Settings 的职责

常见内容：
- rootProject.name。
- include / projectDir 映射。
- pluginManagement 仓库。
- dependencyResolutionManagement 仓库。
- includeBuild 引入构建逻辑或其他 Build。
- 插件解析和项目结构相关配置。

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "Sample"
include(":app", ":core:common")
```

插件仓库和普通依赖仓库是不同解析入口，不要混淆。

## 3. Root Project 与 Subproject

根项目可以声明插件版本、统一任务或构建逻辑入口。子项目负责模块自身插件和依赖。现代大型工程应尽量使用 Convention Plugin，而不是在根脚本中通过 allprojects/subprojects 大范围修改所有模块。

## 4. Gradle Properties 的来源

常见来源包括：
- 命令行 `-Pname=value`。
- `gradle.properties`。
- 环境变量（通过 Provider API 读取）。
- Gradle 用户级配置。

同名属性可能有优先级规则。敏感信息不应写入提交的项目级 gradle.properties。

## 5. Init Script

Init Script 在构建初始化过程中注入全局构建逻辑，适合企业环境统一仓库镜像、内部插件或临时诊断。它通常位于 Gradle User Home 的 init.d 目录或通过命令参数指定。

风险：
- 开发者本机可能存在项目不可见的全局配置。
- CI 和本地结果可能因 init script 不同而不一致。
- 隐式注入插件会增加排障难度。

企业应对 Init Script 进行版本管理、审计和可观测性设计。

## 6. 跨项目配置与隔离

在一个 Project 的配置代码中直接查找、修改其他 Project 的模型，会产生配置耦合。Isolated Projects 目标是让项目配置更独立，相关约束和支持状态随 Gradle 版本演进。

优先选择：
- Convention Plugins。
- 明确的插件扩展配置。
- Provider 数据流。
- 通过任务输入输出建立依赖。
- Composite Build 分离构建逻辑。

## 7. 实验与验收

1. 新增一个子模块并通过 Settings include。
2. 使用 projectDir 将模块映射到不同目录。
3. 通过 `-P` 传入一个非敏感构建参数。
4. 查看 Gradle User Home 和项目级 gradle.properties 的区别。
5. 找出项目中是否存在 allprojects/subprojects 跨模块配置。

**验收标准：** 能清晰区分 Build、Settings、Project 和 Init Script，能识别隐式配置来源。
