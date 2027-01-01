# 04. 多模块架构与 Convention Plugins

> 目标：把单体 Android 工程拆分为有清晰边界的模块，并将重复构建配置收敛为可复用约定插件。

## 1. 为什么拆模块

模块化的价值不是目录变多，而是建立可验证的依赖边界：
- 降低编译影响范围。
- 让团队可以并行开发。
- 隔离基础能力与业务功能。
- 明确 API / implementation 边界。
- 为独立测试、复用和动态交付创造条件。

错误的模块化会增加 Gradle 配置复杂度、依赖解析和维护成本。拆分前先识别稳定边界，不要按每个 Activity 或每个类拆模块。

## 2. 一个可演进的模块结构

```text
app/
core/
  common/
  model/
  network/
  database/
feature/
  home/
  profile/
build-logic/
```

建议依赖方向：

```text
app -> feature:* -> core:*
                 -> core:*
core:* 不依赖 feature:*
feature 之间默认不直接依赖
```

跨 Feature 通信优先通过公共接口、导航契约或应用层协调，避免循环依赖。

## 3. Settings 纳入模块

```kotlin
rootProject.name = "ArchitectureLab"

include(":app")
include(":core:common")
include(":core:network")
include(":feature:home")
include(":feature:profile")
```

`include()` 声明同一个 Gradle Build 中的项目。模块路径与目录映射可通过 Settings 配置。

## 4. 为什么需要 Convention Plugins

多个模块重复写 Android 插件、编译选项、测试配置和 Lint 配置，会逐渐产生漂移。Convention Plugin 将团队约定封装成插件，例如：
- `company.android.library`
- `company.android.application`
- `company.android.feature`
- `company.kotlin.library`

模块只声明意图，不重复维护实现细节。

## 5. build-logic 示例结构

```text
build-logic/
├── settings.gradle.kts
├── build.gradle.kts
└── convention/
    ├── build.gradle.kts
    └── src/main/kotlin/
        └── AndroidLibraryConventionPlugin.kt
```

根 Settings：

```kotlin
pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
```

Convention 插件模块通过 `java-gradle-plugin` 注册插件 ID，并声明实现类。实际依赖版本必须与主工程 AGP/KGP 兼容。

## 6. 插件实现思路

```kotlin
class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.apply("com.android.library")
        target.pluginManager.apply("org.jetbrains.kotlin.android")

        target.extensions.configure<com.android.build.api.dsl.LibraryExtension> {
            compileSdk = 35
            defaultConfig {
                minSdk = 23
            }
        }
    }
}
```

这是展示插件职责的简化示例。真实工程中应通过集中版本/配置入口管理 compileSdk 等值，并根据 AGP 版本选择对应的公开类型。不要在插件里硬编码所有业务模块的特有配置。

## 7. buildSrc 与 build-logic

- `buildSrc` 会自动参与构建逻辑编译，简单项目容易上手，但容易膨胀并扩大构建逻辑耦合。
- 独立的 `build-logic` included build 有清晰边界，更适合多个约定插件和独立测试。
- 两者不是简单的“新旧 API”；应根据复用范围、团队规模和测试需求选择。

## 8. 模块 API 设计

- 默认使用 `implementation`。
- 仅当消费者编译 API 必须暴露某个依赖时才使用 `api`。
- 公共 API 应稳定、最小化，避免把实现细节泄露给所有模块。
- 通过架构测试或依赖规则防止 feature 反向依赖 app。

## 9. 实验与验收

1. 将网络层从 app 移到 `:core:network`。
2. 创建一个 Android Library Convention Plugin。
3. 让两个模块应用同一个约定插件。
4. 故意制造一次反向依赖，解释为什么架构不合理。
5. 对比拆分前后模块依赖图和构建任务范围。

**验收标准：** 能说明模块边界的价值，能创建并复用约定插件，能避免循环依赖。
