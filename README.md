# Android Gradle：从入门到构建架构师

本课程面向有 Android 开发经验、希望真正理解 Gradle 并具备构建系统设计能力的开发者。课程不是 API 清单，而是以一个持续演进的 Android 多模块工程为主线，学习构建模型、依赖治理、插件开发、性能、质量、安全和 CI。

## 学习目标

完成课程后，你应能够：
- 解释 Gradle 初始化、配置、执行三个阶段及任务图。
- 维护 Kotlin DSL、Version Catalog、Build Types、Product Flavors 和多模块工程。
- 设计 Convention Plugins，并用公开 API 编写、测试和发布自定义插件。
- 正确使用 Provider / Property / Task API，设计可增量、可缓存的任务。
- 分析依赖解析、构建性能、Configuration Cache 和 CI 环境差异。
- 建立可复现、安全、可追溯的 Android 构建与发布流程。

## 课程地图

### 第一阶段：基础认知
1. [Gradle 与 Android 构建体系](docs/gradle-android/01-gradle-basics.md)
2. [依赖管理与 Version Catalog](docs/gradle-android/02-dependencies-and-version-catalog.md)
3. [Build Types、Product Flavors 与签名](docs/gradle-android/03-build-variants-and-signing.md)

### 第二阶段：Android 工程构建
4. [多模块架构与 Convention Plugins](docs/gradle-android/04-multi-module-and-convention-plugins.md)
5. [自定义插件与 AGP Variant API](docs/gradle-android/05-custom-plugins-and-agp-api.md)
6. [构建性能分析与优化](docs/gradle-android/06-build-performance-optimization.md)
7. [实用插件、自动化与 CI/CD](docs/gradle-android/07-practical-plugins-and-cicd.md)
8. [测试、Lint、R8 与 Release 质量门禁](docs/gradle-android/08-quality-testing-r8-and-release.md)

### 第三阶段：Gradle 核心机制
9. [构建生命周期、项目模型与任务图](docs/gradle-android/09-build-lifecycle-and-task-graph.md)
10. [Task、Provider 与 Property API](docs/gradle-android/10-task-provider-property-api.md)
11. [增量构建、Up-to-date 与 Build Cache](docs/gradle-android/11-incremental-build-and-cache.md)
12. [Settings、Project、Init Script 与构建隔离](docs/gradle-android/12-settings-project-and-init-scripts.md)
13. [高级依赖解析与依赖治理](docs/gradle-android/13-advanced-dependency-governance.md)

### 第四阶段：插件开发与大型工程架构
14. [Composite Build 与构建逻辑拆分](docs/gradle-android/14-composite-builds.md)
15. [AGP Variant、Sources 与 Artifacts API](docs/gradle-android/15-agp-variant-artifacts-api.md)
16. [Configuration Cache、并行与项目隔离](docs/gradle-android/16-configuration-cache-and-isolation.md)
17. [Gradle 插件测试、发布与兼容性](docs/gradle-android/17-plugin-testing-and-publishing.md)

### 第五阶段：架构治理与实战
18. [Gradle、AGP、JDK 与 Kotlin 版本治理](docs/gradle-android/18-toolchain-version-governance.md)
19. [构建诊断、日志与性能分析](docs/gradle-android/19-build-diagnostics.md)
20. [构建安全、可复现构建与供应链治理](docs/gradle-android/20-build-security-and-reproducibility.md)
21. [Gradle Architecture Lab：贯穿式实战工程](docs/gradle-android/21-architecture-lab.md)

## 推荐学习路径

- 入门：01–03，先能读懂并维护一个 Android 工程。
- 工程化：04–08，建立模块规范、插件复用、质量和发布流程。
- 原理：09–13，理解 Gradle 的模型和依赖解析。
- 插件：14–17，能够实现可测试、可维护的构建逻辑。
- 架构：18–20，建立版本、诊断、安全和供应链治理能力。
- 实战：21，在独立 Lab 中验证任务、插件、缓存和多模块设计，再逐步迁移到 Android 工程。

## 贯穿式实验工程

课程配套工程位于 [gradle-architecture-lab](gradle-architecture-lab/README.md)。Lab 01 使用 JVM 多模块工程验证 Gradle 核心机制；Lab 02 在保留 JVM 示例的基础上新增 Android Application 和 Android Library；后续逐步加入 Variant、R8 和 Release 流程。

每章至少完成一个实验：运行命令、观察输出、检查产物，并记录结果。不要直接把示例版本号复制到真实项目；先核对 Gradle、AGP、Kotlin 和 JDK 的兼容矩阵。

## 文档约定

- 示例默认使用 Kotlin DSL；Groovy DSL 会在需要时解释对应差异。
- Gradle API、AGP API、Kotlin Gradle Plugin API 分开讨论，不把它们混为一谈。
- 版本敏感的 API 必须查阅对应版本官方文档；示例不是对所有版本的承诺。
- 生产项目必须先在分支验证，不能仅凭文档示例直接修改发布流水线。
