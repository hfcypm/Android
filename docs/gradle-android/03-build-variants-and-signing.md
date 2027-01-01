# 03. Build Types、Product Flavors 与签名

> 目标：理解 Android Variant 的组成，设计可控的多环境构建，并安全管理发布签名。

## 1. Build Type、Flavor、Variant

- **Build Type** 描述构建方式，常见为 debug / release。
- **Product Flavor** 描述产品维度，例如 dev / staging / prod 或不同品牌。
- **Variant** 是 Build Type 与各 Flavor 维度组合形成的构建变体。

两个 Flavor 维度和两个 Build Type 可能产生多个组合。组合数量会迅速增长，因此要先明确真实发布矩阵，不要为每个可能组合都创建变体。

## 2. Flavor 示例

```kotlin
android {
    flavorDimensions += listOf("environment")

    productFlavors {
        create("dev") {
            dimension = "environment"
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            buildConfigField("String", "BASE_URL", "\"https://dev.example.invalid/\"")
        }
        create("prod") {
            dimension = "environment"
            buildConfigField("String", "BASE_URL", "\"https://api.example.invalid/\"")
        }
    }

    buildFeatures {
        buildConfig = true
    }
}
```

示例域名使用保留的 `.invalid`，实际项目应替换为自己的环境地址。不要把密钥、私有令牌或密码写入 BuildConfig；APK 中的配置都可以被提取。

## 3. 源码集与资源优先级

常见目录：

```text
app/src/
├── main/
├── dev/
├── prod/
├── debug/
├── release/
└── test/
```

变体源码集用于隔离确实不同的代码或资源。不要通过复制整套业务代码来区分环境；优先把环境差异放入配置接口或构建注入点。

## 4. Build Type 与变体过滤

```kotlin
android {
    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".debug"
        }
        getByName("release") {
            isDebuggable = false
        }
    }
}
```

大型 Flavor 矩阵应评估是否需要所有组合。现代 AGP 应优先使用 Android Components Variant API 进行变体启用/禁用；不要在新插件中依赖旧的 `applicationVariants` 内部实现。具体 API 见第 15 章。

## 5. 签名密钥管理

发布签名密钥属于高价值凭据。不得把 keystore、密码或私钥提交到 Git。推荐在受控 CI Secret/密钥服务中保存，开发机本地通过未提交的配置文件或环境变量注入。

示意配置：

```kotlin
android {
    signingConfigs {
        create("release") {
            val storePath = providers.gradleProperty("RELEASE_STORE_FILE").orNull
                ?: System.getenv("RELEASE_STORE_FILE")
            val storePass = providers.gradleProperty("RELEASE_STORE_PASSWORD").orNull
                ?: System.getenv("RELEASE_STORE_PASSWORD")
            val alias = providers.gradleProperty("RELEASE_KEY_ALIAS").orNull
                ?: System.getenv("RELEASE_KEY_ALIAS")
            val keyPass = providers.gradleProperty("RELEASE_KEY_PASSWORD").orNull
                ?: System.getenv("RELEASE_KEY_PASSWORD")

            if (!storePath.isNullOrBlank()) storeFile = file(storePath)
            storePassword = storePass
            keyAlias = alias
            keyPassword = keyPass
        }
    }
}
```

真实项目还应验证 Release 构建在缺少签名凭据时明确失败，而不是悄悄使用 Debug 签名。不要在日志中打印 Secret。

## 6. Release 构建与输出命名

避免使用 AGP 内部类修改 APK 输出文件名。若需要自定义产物命名，应优先使用 AGP 提供的公开 Variant / Artifacts API，或在 CI 归档阶段重命名下载副本。构建产物的真实路径和任务名称可能随 AGP 版本变化。

## 7. 常见风险

- Flavor 组合爆炸，导致 Sync、测试和 CI 时间增长。
- 把服务端密钥放进 BuildConfig 或资源文件。
- 在脚本中硬编码本地绝对路径。
- Release 误用 Debug 签名。
- 仅验证 assemble 成功，却没有安装和冒烟测试。
- 依赖过时的 Variant API 或 AGP 内部实现。

## 8. 实验与验收

1. 创建 dev / prod 两个 Flavor。
2. 生成并安装两个 Debug 变体，确认 applicationId 不同。
3. 检查最终 Manifest 和 BuildConfig。
4. 验证 Release 缺少签名配置时会按预期失败。
5. 画出工程实际需要的 Variant 矩阵，并说明每个变体的用途。

**验收标准：** 能解释变体组合，能隔离环境配置，并能证明签名秘密没有进入仓库。
