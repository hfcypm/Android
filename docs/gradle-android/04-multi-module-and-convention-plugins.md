# 04. 架构篇：多模块拆分与 Convention Plugins（约定插件）

> 当项目拆分为十几个甚至几十个模块（`:core:network`、`:core:ui`、`:feature:home` 等）时，每个模块都复制粘贴 `compileSdk`、`minSdk`、`jvmTarget` 会极其痛苦。本篇带你用 `build-logic` + Convention Plugins 彻底解决这个问题。

---

## 1. 为什么选择 `build-logic` 而不是 `buildSrc`？

| 对比维度 | `buildSrc` | `build-logic`（Composite Build） |
| :--- | :--- | :--- |
| **缓存失效** | 修改任意代码都会导致**整个项目**构建缓存失效 | 仅影响相关模块，增量构建更快 |
| **IDE 隔离** | 与主项目耦合较紧 | 独立工程，结构清晰 |
| **官方推荐** | 早期方案 | Google Now in Android 官方推荐方案 |

---

## 2. 实战案例：从零搭建 `build-logic`

### 第一步：在根项目 `settings.gradle.kts` 中引入 `build-logic`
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

### 第二步：创建 `build-logic/settings.gradle.kts`
让 `build-logic` 也能复用主项目的 `libs.versions.toml`：
```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}
rootProject.name = "build-logic"
include(":convention")
```

### 第三步：配置 `build-logic/convention/build.gradle.kts`
```kotlin
plugins {
    `kotlin-dsl`
}

group = "com.example.buildlogic"

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("androidLibrary") {
            id = "myapp.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
    }
}
```

### 第四步：编写 `AndroidLibraryConventionPlugin.kt`
在 `build-logic/convention/src/main/kotlin/AndroidLibraryConventionPlugin.kt` 中统一所有 Library 模块的公共配置：

```kotlin
import com.android.build.gradle.LibraryExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.library")
            pluginManager.apply("org.jetbrains.kotlin.android")

            extensions.configure<LibraryExtension> {
                compileSdk = 35
                defaultConfig {
                    minSdk = 24
                    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                }
                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_17
                    targetCompatibility = JavaVersion.VERSION_17
                }
            }

            extensions.configure<KotlinAndroidProjectExtension> {
                jvmToolchain(17)
            }
        }
    }
}
```

### 第五步：在 `build-logic` 中访问 `libs.versions.toml` 并封装 Compose 插件
在 `build-logic/convention/src/main/kotlin/AndroidComposeConventionPlugin.kt` 中，演示如何在约定插件里读取 `libs.versions.toml` 的依赖：

```kotlin
import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType

class AndroidComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

            extensions.configure(CommonExtension::class.java) {
                buildFeatures {
                    compose = true
                }
            }

            dependencies {
                val bom = libs.findLibrary("androidx-compose-bom").get()
                add("implementation", platform(bom))
                add("androidTestImplementation", platform(bom))
            }
        }
    }
}
```

### 第六步：在业务模块中使用
现在 `:core:network/build.gradle.kts` 只需要几行代码即可完成全部基础配置：
```kotlin
plugins {
    id("myapp.android.library")
}

android {
    namespace = "com.example.core.network"
}

dependencies {
    implementation(libs.bundles.network)
}
```
