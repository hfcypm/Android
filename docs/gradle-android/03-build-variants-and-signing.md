# 03. 实战篇：BuildTypes、ProductFlavors 与多渠道/多环境打包

> 实际项目中，我们经常需要区分开发/测试/生产环境，同时可能还需要针对不同应用市场（华为、小米、Google Play 等）或不同客户定制版本。本篇通过完整实战案例带你掌握变体（Build Variants）配置。

---

## 1. 核心概念：BuildType × ProductFlavor = BuildVariant

- **BuildType（构建类型）**：决定**怎么构建**（是否可调试、是否开启混淆、签名配置等），默认有 `debug` 和 `release`。
- **ProductFlavor（产品风味）**：决定**构建什么内容**（不同环境 API 地址、不同渠道号、不同包名后缀等）。
- **BuildVariant（构建变体）**：两者的笛卡尔积。例如 `dev` + `huawei` + `release` = `devHuaweiRelease`。

---

## 2. 实战案例 1：多环境（Dev / Staging / Prod）+ 多渠道配置

在 `app/build.gradle.kts` 中配置：

```kotlin
android {
    // 1. 声明风味维度（顺序决定优先级）
    flavorDimensions += listOf("env", "channel")

    productFlavors {
        // 环境维度
        create("dev") {
            dimension = "env"
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            buildConfigField("String", "BASE_URL", "\"https://dev-api.example.com/\"")
            resValue("string", "app_name", "MyApp(Dev)")
        }
        create("prod") {
            dimension = "env"
            buildConfigField("String", "BASE_URL", "\"https://api.example.com/\"")
            resValue("string", "app_name", "MyApp")
        }

        // 渠道维度
        create("googlePlay") {
            dimension = "channel"
            manifestPlaceholders["CHANNEL_VALUE"] = "google_play"
        }
        create("huawei") {
            dimension = "channel"
            manifestPlaceholders["CHANNEL_VALUE"] = "huawei"
        }
    }

    buildFeatures {
        buildConfig = true
    }
}
```

在 `AndroidManifest.xml` 中接收渠道占位符：
```xml
<application android:label="@string/app_name">
    <meta-data
        android:name="APP_CHANNEL"
        android:value="${CHANNEL_VALUE}" />
</application>
```

---

## 3. 实战案例 2：安全管理签名配置（不把密码提交到 Git）

将签名信息放在 `local.properties`（已在 `.gitignore` 中忽略）或环境变量中：

`local.properties`：
```properties
RELEASE_STORE_FILE=keystore/release.jks
RELEASE_STORE_PASSWORD=your_store_pwd
RELEASE_KEY_ALIAS=my_key
RELEASE_KEY_PASSWORD=your_key_pwd
```

`app/build.gradle.kts` 读取配置：
```kotlin
import java.util.Properties

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

android {
    signingConfigs {
        create("release") {
            storeFile = file(localProps.getProperty("RELEASE_STORE_FILE", "keystore/release.jks"))
            storePassword = localProps.getProperty("RELEASE_STORE_PASSWORD") ?: System.getenv("RELEASE_STORE_PASSWORD")
            keyAlias = localProps.getProperty("RELEASE_KEY_ALIAS") ?: System.getenv("RELEASE_KEY_ALIAS")
            keyPassword = localProps.getProperty("RELEASE_KEY_PASSWORD") ?: System.getenv("RELEASE_KEY_PASSWORD")
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
    }
}
```

---

## 4. 实战案例 3：自动重命名输出的 APK 文件

默认输出的 `app-prod-huawei-release.apk` 不包含版本号和日期，可以通过以下配置自动重命名为 `MyApp_v1.2.0_prodHuawei_release_20261205.apk`：

```kotlin
import java.text.SimpleDateFormat
import java.util.Date

android {
    applicationVariants.all {
        val variant = this
        variant.outputs
            .map { it as com.android.build.gradle.internal.api.BaseVariantOutputImpl }
            .forEach { output ->
                val date = SimpleDateFormat("yyyyMMdd").format(Date())
                val fileName = "MyApp_v${variant.versionName}_${variant.flavorName}_${variant.buildType.name}_$date.apk"
                output.outputFileName = fileName
            }
    }
}
```

---

## 5. 实战案例 4：按变体隔离源码/资源 + 过滤无用变体

### 5.1 为不同变体放置专属代码与资源
Gradle 会自动按变体名称合并目录，优先级：**BuildType > ProductFlavor > main**：
```text
app/src/
├── main/           # 所有变体共享的代码与资源
├── dev/            # 仅 dev 风味生效（可放测试入口页面、Mock 数据）
├── prod/           # 仅 prod 风味生效
└── release/        # 仅 release 构建类型生效
```

### 5.2 过滤不需要的构建变体（减少 AS Sync 与构建耗时）
例如不需要打 `devHuaweiRelease` 包，可通过 `androidComponents.beforeVariants` 精准禁用：
```kotlin
androidComponents {
    beforeVariants { variantBuilder ->
        if (variantBuilder.flavorName == "devHuawei" && variantBuilder.buildType == "release") {
            variantBuilder.enable = false
        }
    }
}
```
