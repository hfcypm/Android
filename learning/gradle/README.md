# Gradle 专题学习包

这是 Android 技术学习仓库中的独立专题。Gradle 的课程、案例工程、构建脚本和 CI 都集中在本目录；后续 Kotlin、Jetpack Compose、架构组件、性能优化等专题使用各自独立目录，不与 Gradle 案例混放。

## 学习路线

- [课程文档](lessons/README.md)：从基础到构建架构治理的系统课程。
- [编号案例总览](cases/README.md)：01–06 按顺序实践，每个案例有目标、前置知识、操作步骤和验收标准。
- [可运行实验工程](lab/README.md)：统一的 Gradle 多模块工程，案例通过不同模块和配置逐步演进。

## 案例顺序

| 编号 | 案例 | 核心知识 | 验收产物 |
|---|---|---|---|
| 01 | Gradle 核心机制 | JVM 多模块、任务图、Convention Plugin、自定义 Task | JVM 程序与 build-info |
| 02 | Android 多模块工程 | Android App / Library、AGP、模块依赖 | Debug APK |
| 03 | Build Variants 与 Variant API | Build Types、Product Flavors、Variant API | Free/Pro 多变体 APK 与变体信息任务 |
| 04 | 测试、Lint、R8 与 Release | 单元测试、Lint、混淆、Release 构建 | 测试报告、Lint 报告、Release APK |
| 05 | 自定义插件与 TestKit | Plugin API、Task API、功能测试 | 可复用插件与自动化测试 |
| 06 | 依赖治理与构建供应链 | Dependency Locking、Verification、版本可复现 | 锁文件与校验元数据 |

**建议严格按 01 → 06 学习。** 后一个案例会复用前面案例的工程，不需要每次重新创建项目。

## 快速开始

环境基线：JDK 17、Gradle 9.6.0、Android SDK Platform 36、Build Tools 36.0.0。AGP 9.5.0 的兼容要求见 [官方发布说明](https://developer.android.com/build/releases/agp-9-5-0-release-notes)。

~~~bash
cd learning/gradle/lab
gradle --version
gradle projects
gradle :app:run
gradle :android-app:assembleFreeDebug
gradle :android-app:testFreeDebugUnitTest
gradle -p build-logic test
~~~

CI 会使用固定版本验证 JVM 实验、Android 变体、单元测试、Lint 和插件 TestKit 测试。

## 目录约定

- lessons/：解释原理，按章节编号。
- cases/：按案例编号安排学习任务。
- lab/：案例实际运行的工程代码。
- cases/NN-*/README.md：每个案例唯一入口，说明阅读材料、要改的代码、命令和验收标准。

后续新增 Gradle 案例必须使用下一个连续编号；新增其他 Android 技术专题时，放到仓库其他专题目录，不要把非 Gradle 案例放进本目录。
