# 02. 依赖管理与 Version Catalog

> 目标：理解依赖配置的可见性和传递性，能够集中管理版本、分析依赖图并处理冲突。

## 1. 依赖声明不是下载按钮

依赖解析会综合直接依赖、传递依赖、版本约束、平台/BOM、仓库和变体属性，最终为某个 Configuration 选择可用组件。不同配置可能解析出不同结果，例如 Debug 和 Release classpath。

## 2. 常用依赖配置

| 配置 | 用途 | 典型场景 |
|---|---|---|
| implementation | 编译和运行依赖，不向消费者暴露编译 API | 默认选择 |
| api | 将依赖暴露给消费者的编译 classpath | 公共 API 的类型确实来自该依赖 |
| compileOnly | 编译可见，运行时不由该配置提供 | 宿主或运行环境提供的 API |
| runtimeOnly | 运行时需要，编译时不需要 | 运行时驱动/实现 |
| testImplementation | 本地 JVM 单元测试依赖 | JUnit、MockK |
| androidTestImplementation | Android 仪器测试依赖 | Espresso、AndroidX Test |

`api` 不应为了“方便所有模块都能访问”而滥用；它会扩大消费者编译 classpath 和模块耦合。

## 3. Version Catalog

`gradle/libs.versions.toml`：

```toml
[versions]
agp = "8.x"
kotlin = "2.x"
junit = "4.13.2"

[libraries]
junit = { module = "junit:junit", version.ref = "junit" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
```

使用：

```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
}

dependencies {
    testImplementation(libs.junit)
}
```

版本占位符仅用于展示结构；不要把示例中的主版本号直接当成兼容建议。Catalog 提供别名和版本声明，不等同于锁定最终解析结果。

## 4. BOM / Platform

BOM 为一组模块提供版本约束：

```kotlin
dependencies {
    implementation(platform("com.example:example-bom:1.2.0"))
    implementation("com.example:example-core")
    implementation("com.example:example-json")
}
```

普通 `platform` 通常提供可参与冲突解析的约束；`enforcedPlatform` 会强制平台约束并可能影响消费者，必须谨慎。AndroidX Compose BOM 是常见例子，但应使用官方发布的 BOM 版本。

## 5. 本地模块与文件依赖

```kotlin
dependencies {
    implementation(project(":core:network"))
}
```

本地模块通常比随意散落的 AAR/JAR 更容易追踪源码、变更和依赖关系。文件依赖缺少丰富的模块元数据，容易隐藏传递依赖问题；确需使用时，应记录来源、版本和校验方式。

## 6. 依赖排查命令

```bash
./gradlew :app:dependencies --configuration debugRuntimeClasspath
./gradlew :app:dependencyInsight \
  --dependency okhttp \
  --configuration debugRuntimeClasspath
```

阅读输出时重点关注：
- 哪个模块引入了依赖？
- 是直接依赖还是传递依赖？
- 哪些版本参与了冲突？
- 最终选择哪个版本，选择原因是什么？
- Debug / Release / Test 的解析结果是否不同？

## 7. 处理冲突的优先顺序

1. 升级或替换引入旧依赖的上游库。
2. 使用 BOM 或 dependency constraints 表达兼容范围。
3. 对明确不需要的传递依赖使用 `exclude`，并验证运行时。
4. 只有在了解影响范围后，才使用 resolutionStrategy 强制版本。

```kotlin
dependencies {
    constraints {
        implementation("com.squareup.okhttp3:okhttp:4.12.0") {
            because("Align the application network stack")
        }
    }
}
```

这是示意约束，不代表所有工程都应使用该版本。

## 8. 仓库配置与信任边界

通常在 Settings 中统一管理插件仓库和依赖仓库，并考虑：

```kotlin
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
```

仓库顺序、内容过滤和企业镜像策略会影响解析结果。不要为了解决一次下载失败就无差别增加未知 Maven 仓库。

## 9. 实验与验收

1. 为项目创建 Version Catalog，至少管理一个插件和三个库。
2. 输出 `:app` 的 Debug Runtime 依赖树。
3. 使用 dependencyInsight 找出一个传递依赖的来源。
4. 人为制造版本约束差异，观察最终选择结果。
5. 解释 Version Catalog、BOM、Dependency Locking 的区别。

**验收标准：** 能读懂依赖树，能说明最终版本如何选出，并能选择风险最小的冲突修复方式。
