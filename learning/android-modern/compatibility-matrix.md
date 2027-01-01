# Android Modern 版本兼容矩阵

本页记录仓库可运行 Sample Lab 的明确构建基线，并区分“示例工程版本”与“任意业务项目的升级建议”。Android 工具链存在版本耦合，升级前必须结合 Android Gradle Plugin、Gradle、JDK、Kotlin 和 Android Studio 发布说明核对。

## Sample Lab 当前基线

| 组件 | 版本 | 说明 |
|---|---:|---|
| JDK | 17 | AGP 8.13.x 所需运行时基线 |
| Gradle | 8.13 | Sample Lab 构建版本 |
| Android Gradle Plugin | 8.13.2 | Android 构建插件 |
| Kotlin Android Plugin | 2.2.21 | Kotlin 编译插件 |
| compileSdk | 36 | 编译 API |
| targetSdk | 36 | 示例应用目标 API |
| minSdk | 23 | 示例最低 API |
| AndroidX Core KTX | 1.17.0 | 基础 AndroidX |
| AppCompat | 1.7.1 | Activity 主题兼容 |
| Activity KTX | 1.11.0 | Activity Kotlin 扩展 |
| Fragment KTX | 1.8.9 | Fragment Kotlin 扩展 |
| Lifecycle | 2.9.4 | ViewModel、Lifecycle、SavedState |
| kotlinx.coroutines | 1.10.2 | 协程与 Flow |
| JUnit | 4.13.2 | JVM 单元测试 |

版本集中定义在 `samples/android-modern/build.gradle.kts` 与 `app/build.gradle.kts`。本 Sample 暂未引入 Version Catalog；依赖数量较少时保持显式版本，后续依赖增长再迁移到 `gradle/libs.versions.toml`，避免过早增加间接层。

## 兼容性规则

1. **Gradle 与 AGP 必须成对核对。** 不要单独升级 Gradle Wrapper，也不要从其他项目复制任意 AGP 版本。
2. **JDK 运行时与 Java/Kotlin 字节码目标不是同一个概念。** 本工程两者均以 JDK 17 / JVM target 17 为基线。
3. **compileSdk 与 targetSdk 职责不同。** compileSdk 决定可编译的 API；targetSdk 表示应用选择适配的行为变更级别。
4. **Kotlin 插件与 Kotlin 语言/API 版本有关。** 使用新 Kotlin 语言特性时，应检查编译插件、标准库和依赖兼容性。
5. **AndroidX 版本独立演进。** 生命周期、Fragment、Activity 等库不要求所有版本号一致，但应使用兼容组合并查看 release notes。
6. **Compose 是独立的版本治理主题。** 后续引入 Compose 时按 Kotlin/Compose Compiler Gradle Plugin 的当前官方兼容要求配置，不把本 Sample 的 View 系列依赖版本机械套用。
7. **AGP/Gradle 的支持范围会变化。** 本表是仓库当前验证目标，不是长期不变的官方兼容承诺。

## 升级流程

- 查阅 AGP release notes 和 Gradle compatibility matrix。
- 查阅 Kotlin Gradle Plugin compatibility 文档。
- 一次只升级一个工具链维度或一个明确兼容组。
- 执行 Sample Lab 的 assemble、unit test 和 lint。
- 执行 Gradle Lab 的 JVM、TestKit、Android variants 验证。
- 记录升级前后版本、失败日志、修复原因和回滚点。
- 更新本表与 CI，避免文档版本和 CI 版本分叉。

## 不应做的事

- 不要把 Android Studio 版本直接等同于 AGP 版本。
- 不要把 compileSdk 36 误认为只能运行在 Android 16 设备上。
- 不要认为 JDK 21 一定可以无条件替换项目要求的 JDK 17。
- 不要只凭本地 Sync 成功就宣布 CI、Release 和 lint 均通过。
