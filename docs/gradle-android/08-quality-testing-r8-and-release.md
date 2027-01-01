# 08. 质量保障篇：测试、R8 混淆、依赖锁定与安全发布

> 能够执行 `assembleDebug` 只代表项目完成了一次构建，不代表发布质量已经得到保障。本篇把 Gradle 从“编译工具”扩展到“可重复、可验证、可追溯的交付流程”，重点覆盖 Android 团队日常容易遗漏的检查。

---

## 1. 先建立 Android 构建质量检查清单

建议把检查分成四层，而不是只看最后有没有 APK：

| 层级 | 要回答的问题 | 常见 Gradle 任务/手段 |
| --- | --- | --- |
| 编译 | Java/Kotlin、资源和 Manifest 能否正确处理？ | `assembleDebug`、`assembleRelease` |
| 测试 | 单元测试、设备测试是否通过？ | `test`、`connectedAndroidTest` |
| 静态与发布检查 | 依赖、Lint、R8 规则是否存在问题？ | `lint`、Release 构建、依赖报告 |
| 产物验证 | APK/AAB 是否可安装、签名正确、混淆映射已归档？ | `signingReport`、`apkanalyzer`、`bundleRelease` |

查看当前工程真正拥有的任务，不要凭其他项目的任务名猜测：

```bash
./gradlew tasks --all
./gradlew :app:tasks --all
```

Android Gradle Plugin 版本、模块类型和 flavor 配置都会影响任务名称。多变体项目通常会生成类似 `testDevDebugUnitTest`、`lintProdRelease` 的任务。

---

## 2. 单元测试、仪器测试与 Lint

### 2.1 两种 Android 测试的区别

- **本地单元测试**：运行在开发机/JVM 上，通常放在 `src/test`，适合测试纯 Kotlin/Java 逻辑。
- **仪器测试**：运行在 Android 设备或模拟器上，通常放在 `src/androidTest`，适合验证真实 Android Framework 行为、数据库和 UI 集成。

常用命令：

```bash
# 执行所有模块的本地单元测试
./gradlew test

# 只执行 app 的 Debug 单元测试
./gradlew :app:testDebugUnitTest

# 在已连接的设备/模拟器上执行仪器测试
./gradlew :app:connectedDebugAndroidTest

# 执行 Android Lint
./gradlew :app:lint
```

测试报告通常位于模块的 `build/reports/tests/`，Lint 报告通常位于 `build/reports/lint-results-*.html`。具体路径以当前 AGP 版本输出为准。

### 2.2 把检查组合成一个入口

Gradle 的 `check` 是生命周期任务。应用相应插件后，测试、验证任务会挂接到该生命周期任务中。团队可以先尝试：

```bash
./gradlew check
```

Android 项目还应根据项目的变体和设备测试策略，在 CI 中显式执行需要的 Lint、单元测试和仪器测试任务。不要假设一次 `check` 就自动覆盖所有设备测试。

---

## 3. R8：代码压缩、优化与混淆

R8 是 Android 构建链路中的代码优化工具。Release 构建中通常由以下开关控制：

```kotlin
android {
    buildTypes {
        getByName("debug") {
            isMinifyEnabled = false
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}
```

几个容易混淆的概念：

- `isMinifyEnabled = true`：启用 R8 的代码压缩、优化和混淆流程。
- `isShrinkResources = true`：在代码压缩基础上进一步移除未使用资源；通常与代码压缩配合使用。
- `proguard-rules.pro`：放置需要保留的类、成员或其他 R8 规则。规则应尽量精确，避免大范围 `-keep` 让优化失效。
- Debug 默认关闭混淆是常见开发选择，不代表 Release 可以永远不验证 R8。

### 3.1 如何确认 R8 真的执行了

```bash
# 执行 Release 构建
./gradlew :app:assembleRelease

# 或者生成 Android App Bundle
./gradlew :app:bundleRelease
```

检查 Release 构建日志以及模块的 `build/outputs/mapping/<variant>/` 输出目录。启用 R8 的变体通常会产生：

| 文件 | 用途 |
| --- | --- |
| `mapping.txt` | 混淆前后类名/成员名映射，用于还原堆栈 |
| `seeds.txt` | 被保留的类和成员 |
| `usage.txt` | 被移除的代码信息 |
| `configuration.txt` | 本次构建合并后的 R8 配置 |

实际文件是否生成取决于 AGP/R8 版本和构建配置。不要只通过 APK 文件存在与否判断 R8 是否生效。

### 3.2 为什么 mapping.txt 必须归档

线上崩溃堆栈如果经过混淆，必须使用**与该 APK/AAB 完全对应**的 `mapping.txt` 才能正确 Retrace。每个正式发布版本都应把 mapping 文件与版本号、Git commit、产物一起归档；不要覆盖旧版本的映射文件，也不要把它当作普通临时构建产物删除。

R8 官方文档：[https://developer.android.com/build/shrink-code](https://developer.android.com/build/shrink-code)

---

## 4. 依赖锁定：避免“同一份代码，不同时间构建出不同依赖”

Version Catalog 负责集中声明依赖坐标和版本；它本身不等于依赖锁定。对于需要可重复构建的项目，可以启用 Gradle Dependency Locking。

在根项目 `build.gradle.kts` 中：

```kotlin
allprojects {
    dependencyLocking {
        lockAllConfigurations()
    }
}
```

首次生成或更新锁文件：

```bash
./gradlew :app:dependencies --write-locks
```

后续依赖版本变更应通过有意的更新操作完成，并审查锁文件 diff。锁文件需要提交到 Git，不能只保存在开发者本机。

注意：锁定的是解析后的模块版本；它不能代替依赖来源校验，也不能解决所有动态版本、文件依赖或插件解析问题。

官方文档：[https://docs.gradle.org/current/userguide/dependency_locking.html](https://docs.gradle.org/current/userguide/dependency_locking.html)

---

## 5. 依赖校验：确认下载到的依赖没有被意外替换

Dependency Verification 可以校验依赖制品的 checksum 或签名。首次建立校验元数据时：

```bash
./gradlew help --write-verification-metadata sha256
```

Gradle 会生成或更新 `gradle/verification-metadata.xml`。首次生成后必须人工审查文件中的组件坐标、校验值和来源，再提交到版本库。不要把未经审查的一次性生成结果视为可信名单。

之后普通构建会依据校验元数据检查依赖制品；依赖升级时，应通过受控流程更新校验元数据并审查变更。

官方文档：[https://docs.gradle.org/current/userguide/dependency_verification.html](https://docs.gradle.org/current/userguide/dependency_verification.html)

---

## 6. Java Toolchain：让团队和 CI 使用一致的 JDK

不要仅依赖每个人电脑上的默认 JDK。可以在 Java/Kotlin 插件支持的模块中声明工具链：

```kotlin
java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}
```

Kotlin JVM 模块还应按当前 Kotlin Gradle Plugin 版本配置 Kotlin JVM Toolchain，并确保 Java 与 Kotlin 的目标字节码版本一致。Android 模块则通常通过 Android `compileOptions` 和 Kotlin 的 JVM target/toolchain 配置保持一致。

检查 CI 中使用的 JDK 版本，并在构建日志中确认 Gradle 实际使用的 JVM：

```bash
./gradlew --version
```

注意区分：
- **运行 Gradle 的 JDK**：启动 Gradle Daemon 的 JVM。
- **编译工具链**：编译 Java/Kotlin 源码时使用的工具版本。
- **字节码目标版本**：生成的 class 文件兼容到哪个 Java 版本。

这三个概念相关，但不是同一个设置。

---

## 7. 一套适合 CI 的 Release 质量门禁

以下是一个思路示例，任务名称需要根据项目的模块和变体调整：

```yaml
- name: Show Gradle and JDK versions
  run: ./gradlew --version

- name: Run unit tests
  run: ./gradlew test

- name: Run Android lint
  run: ./gradlew :app:lint

- name: Assemble release
  run: ./gradlew :app:assembleRelease

- name: Build release bundle
  run: ./gradlew :app:bundleRelease
```

Release 构建必须使用安全管理的签名材料。签名密码、私钥和发布凭据应放在 CI Secrets 或受控密钥服务中，不得写进仓库、日志或普通 Gradle 配置文件。

建议把以下文件作为发布归档的一部分：
- APK/AAB；
- 对应变体的 `mapping.txt`；
- 版本号、Git commit SHA 和构建记录；
- 测试与 Lint 报告。

---

## 8. 动手练习

按顺序完成，每一步都要观察输出，不要只复制命令：

1. 执行 `./gradlew tasks --all`，找出当前项目的单元测试、Lint、Release 打包任务。
2. 执行一次 `./gradlew :app:testDebugUnitTest`，找到 HTML 测试报告。
3. 检查 Release 的 `isMinifyEnabled`，执行 Release 构建并定位 `mapping.txt`。
4. 对比 `gradle/libs.versions.toml` 与 Dependency Locking 的职责。
5. 生成依赖锁文件，查看 Git diff，解释某个依赖为什么被锁定到该版本。
6. 在 CI 中输出 `./gradlew --version`，确认 Gradle 运行时 JDK。

### 自测题

1. `isMinifyEnabled = false` 是否意味着 Debug 编译没有经过 Gradle？
2. 为什么线上崩溃分析必须保留与发布包对应的 `mapping.txt`？
3. Version Catalog 和 Dependency Locking 分别解决什么问题？
4. `testDebugUnitTest` 与 `connectedDebugAndroidTest` 的运行环境有什么不同？
5. 为什么 CI 不能把签名密码直接写进 `build.gradle.kts`？

完成后，应该能够解释一次 Android Release 从依赖解析、编译测试、R8 优化到签名和产物归档的完整链路。
