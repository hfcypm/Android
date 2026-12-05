# 02. 进阶篇：依赖管理与 Version Catalog 实战

> 依赖管理混乱是大型 Android 项目最常见的问题之一。本篇深入讲解依赖作用域、依赖冲突排查，以及 Google 官方推荐的 Version Catalog（`libs.versions.toml`）实战。

---

## 1. 依赖配置关键字详解

| 配置关键字 | 编译期可见 | 打包进 APK | 传递性（其他模块依赖我时） | 典型使用场景 |
| :--- | :---: | :---: | :---: | :--- |
| `implementation` | ✅ | ✅ | ❌（隐藏） | 绝大多数业务依赖，能加快增量编译 |
| `api` | ✅ | ✅ | ✅（暴露） | 基础库向外暴露公共接口（如 `:core:ui` 暴露 Compose） |
| `compileOnly` | ✅ | ❌ | ❌ | 仅编译期需要的注解或系统已有库（如 `javax.inject`） |
| `runtimeOnly` | ❌ | ✅ | ❌ | 仅运行时需要的实现类（如某些日志实现） |
| `testImplementation` | 仅单测 | ❌ | ❌ | JUnit、MockK 等本地单元测试库 |
| `androidTestImplementation` | 仅仪器测试 | ❌ | ❌ | Espresso、Compose UI Test |

---

## 2. Version Catalog（`libs.versions.toml`）完全指南

在 `gradle/libs.versions.toml` 中集中管理所有版本号、库和插件：

```toml
[versions]
agp = "8.7.2"
kotlin = "2.0.21"
coreKtx = "1.15.0"
retrofit = "2.11.0"
okhttp = "4.12.0"
coroutines = "1.9.0"

[libraries]
androidx-core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "coreKtx" }
retrofit-core = { group = "com.squareup.retrofit2", name = "retrofit", version.ref = "retrofit" }
retrofit-gson = { group = "com.squareup.retrofit2", name = "converter-gson", version.ref = "retrofit" }
okhttp-logging = { group = "com.squareup.okhttp3", name = "logging-interceptor", version.ref = "okhttp" }
kotlinx-coroutines-android = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-android", version.ref = "coroutines" }

[bundles]
# 将常用的一组依赖打包成一个 bundle
network = ["retrofit-core", "retrofit-gson", "okhttp-logging"]

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
android-library = { id = "com.android.library", version.ref = "agp" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
```

在 `app/build.gradle.kts` 中使用：
> **命名映射规则**：`libs.versions.toml` 中的短横线 `-` 或下划线 `_` 在 Kotlin DSL 中会自动转换为点 `.`。例如 `androidx-core-ktx` 对应 `libs.androidx.core.ktx`。

```kotlin
dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    // 一次性引入整个网络依赖组
    implementation(libs.bundles.network)
}
```

---

## 3. BOM（Bill of Materials）与本地模块/AAR 依赖

### 3.1 使用 BOM 统一管理系列库版本（如 Compose BOM）
使用 BOM 后，引入同一系列下的子库时**无需再写版本号**，由 BOM 自动对齐兼容版本：
```kotlin
dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    // 无需指定版本号
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
}
```

### 3.2 依赖本地子模块与本地 `.aar` / `.jar`
```kotlin
dependencies {
    // 依赖本地其他模块
    implementation(project(":core:network"))

    // 依赖 libs 目录下的所有 jar/aar 文件
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar", "*.aar"))))
}
```

---

## 4. 实战案例：排查与解决依赖冲突

### 案例 1：使用命令行定位冲突来源
当出现 `Duplicate class` 或某库被意外升级/降级时，运行：
```bash
# 查看 app 模块 release 运行时的完整依赖树
./gradlew :app:dependencies --configuration releaseRuntimeClasspath > deps.txt

# 精准查看某个库的传递路径（例如 okhttp）
./gradlew :app:dependencyInsight --dependency okhttp --configuration releaseRuntimeClasspath
```

### 案例 2：排除（`exclude`）冲突的传递依赖
假设某个第三方 SDK 内部依赖了旧版 `protobuf-java`，与项目中的 `protobuf-javalite` 冲突：
```kotlin
dependencies {
    implementation("com.example:third-party-sdk:1.2.0") {
        exclude(group = "com.google.protobuf", module = "protobuf-java")
    }
}
```

### 案例 3：全局强制统一某个库的版本
在 `app/build.gradle.kts` 中强制所有传递依赖统一使用指定版本的 `okio`：
```kotlin
configurations.configureEach {
    resolutionStrategy {
        force("com.squareup.okio:okio:3.9.0")
        // 或者在发现版本冲突时直接构建失败，便于严格管控
        // failOnVersionConflict()
    }
}
```
