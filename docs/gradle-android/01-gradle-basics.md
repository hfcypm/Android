# 01. 入门篇：Gradle 核心概念与 Android 项目结构

> 本篇带你从零理解 Gradle 的核心工作机制，看懂 Android 项目中每一个 Gradle 配置文件的作用，并通过实战学会编写自己的第一个 Gradle Task。

---

## 1. Gradle 是什么？

Gradle 是一个基于 JVM 的现代化**自动化构建工具**，在 Android 开发中由 **AGP（Android Gradle Plugin）** 驱动，负责：
- 管理第三方库与本地模块依赖
- 编译 Kotlin/Java 源码、处理注解（KSP/KAPT）
- 打包资源文件（res、assets）、生成 `R.java` / `BuildConfig`
- 代码混淆（R8）、签名并生成最终的 `.apk` 或 `.aab`

---

## 2. 核心概念：Project、Task 与生命周期

### 2.1 Project 与 Task
- **Project**：每个 `build.gradle.kts` 对应一个 `Project` 实例（根项目或子模块如 `:app`、`:core:network`）。
- **Task**：构建的最小执行单元，例如 `compileDebugKotlin`、`assembleRelease`、`clean`。Task 之间可以声明依赖关系（`dependsOn`）。

### 2.2 Gradle 构建的三个阶段
1. **Initialization（初始化阶段）**：读取 `settings.gradle.kts`，确定有哪些模块参与构建，为每个模块创建 `Project` 对象。
2. **Configuration（配置阶段）**：执行所有模块的 `build.gradle.kts` 脚本，构建 Task 有向无环图（DAG）。**注意：无论执行哪个 Task，所有模块的配置脚本都会在此阶段运行，因此不要在脚本顶层写耗时操作！**
3. **Execution（执行阶段）**：按 DAG 顺序真正执行目标 Task 及其前置依赖 Task。

---

## 3. Android 项目 Gradle 文件全景

```text
MyAndroidApp/
├── gradle/
│   ├── libs.versions.toml          # Version Catalog 统一版本目录
│   └── wrapper/
│       └── gradle-wrapper.properties # 指定 Gradle 版本
├── build.gradle.kts                # 根项目配置（声明插件版本，apply false）
├── settings.gradle.kts             # 仓库配置、包含的子模块列表
├── gradle.properties               # JVM 参数、构建缓存、AndroidX 等全局开关
└── app/
    └── build.gradle.kts            # App 模块具体构建配置
```

### 3.1 `settings.gradle.kts`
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
rootProject.name = "MyAndroidApp"
include(":app")
include(":core:network")
```

### 3.2 根级 `build.gradle.kts`
```kotlin
plugins {
    // apply false 表示只声明插件和版本，不直接应用到根项目
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
}
```

### 3.3 `gradle.properties`
```properties
# JVM 内存配置
org.gradle.jvmargs=-Xmx4096m -Dfile.encoding=UTF-8
# 开启并行构建与构建缓存
org.gradle.parallel=true
org.gradle.caching=true
# 开启配置缓存（大幅提升二次构建速度）
org.gradle.configuration-cache=true
# AndroidX 支持
android.useAndroidX=true
```

---

## 4. 常用 Gradle Wrapper 命令

始终使用项目自带的 `./gradlew`（Windows 为 `gradlew.bat`），保证团队 Gradle 版本完全一致：

```bash
# 查看所有可用 Task
./gradlew tasks

# 清理构建产物
./gradlew clean

# 打 Debug 包
./gradlew :app:assembleDebug

# 打 Release 包
./gradlew :app:assembleRelease

# 运行单元测试
./gradlew testDebugUnitTest

# 离线模式构建（无网络时使用本地缓存）
./gradlew assembleDebug --offline
```

---

## 5. 实战案例：编写自定义 Gradle Task

### 案例 1：理解配置阶段 vs 执行阶段（避坑必看）
很多新手会把逻辑直接写在 `tasks.register("myTask") { ... }` 里面而没有包在 `doLast` 中：

```kotlin
tasks.register("badTask") {
    // ❌ 错误：这段代码在 Configuration 阶段就会执行！哪怕你运行的是 ./gradlew clean
    println("badTask 正在配置阶段执行...")
}

tasks.register("goodTask") {
    // ✅ 正确：doFirst / doLast 中的代码只会在真正执行该 Task 时运行
    doFirst { println("1. Task 开始前准备") }
    doLast { println("2. Task 核心逻辑执行") }
}
```

### 案例 2：统计并打印当前构建信息
在 `app/build.gradle.kts` 中添加一个自定义 Task，用于输出包名、版本号和当前构建时间：

```kotlin
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

tasks.register("printAppInfo") {
    group = "custom"
    description = "打印当前 App 模块的基本构建信息"

    // 捕获配置期需要的值（兼容 Configuration Cache）
    val appId = android.defaultConfig.applicationId
    val vName = android.defaultConfig.versionName
    val vCode = android.defaultConfig.versionCode

    doLast {
        val now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
        println("========================================")
        println("ApplicationId : $appId")
        println("Version       : $vName ($vCode)")
        println("Build Time    : $now")
        println("========================================")
    }
}
```
运行测试：
```bash
./gradlew :app:printAppInfo
```

### 案例 2：打包完成后自动检查 APK 体积
```kotlin
tasks.register("checkDebugApkSize") {
    group = "verification"
    dependsOn("assembleDebug")

    val apkDir = layout.buildDirectory.dir("outputs/apk/debug")
    doLast {
        val apkFile = apkDir.get().asFile.walkTopDown().firstOrNull { it.extension == "apk" }
        if (apkFile != null) {
            val sizeMb = apkFile.length() / (1024.0 * 1024.0)
            println("APK 路径: ${apkFile.absolutePath}")
            println("APK 大小: ${"%.2f".format(sizeMb)} MB")
            if (sizeMb > 50.0) {
                throw GradleException("APK 体积超过 50MB 阈值！当前为 ${"%.2f".format(sizeMb)} MB")
            }
        }
    }
}
```
