# Gradle 课程目录

课程按由浅入深的顺序组织。先掌握 Android 项目日常构建，再理解 Gradle 内部模型，最后学习插件开发、性能和供应链治理。

## 第一阶段：基础认知
1. [Gradle 与 Android 构建体系](01-gradle-basics.md)
2. [依赖管理与 Version Catalog](02-dependencies-and-version-catalog.md)
3. [Build Types、Product Flavors 与签名](03-build-variants-and-signing.md)

## 第二阶段：Android 工程构建
4. [多模块架构与 Convention Plugins](04-multi-module-and-convention-plugins.md)
5. [自定义插件与 AGP Variant API](05-custom-plugins-and-agp-api.md)
6. [构建性能分析与优化](06-build-performance-optimization.md)
7. [实用插件、自动化与 CI/CD](07-practical-plugins-and-cicd.md)
8. [测试、Lint、R8 与 Release 质量门禁](08-quality-testing-r8-and-release.md)

## 第三阶段：Gradle 核心机制
9. [构建生命周期、项目模型与任务图](09-build-lifecycle-and-task-graph.md)
10. [Task、Provider 与 Property API](10-task-provider-property-api.md)
11. [增量构建、Up-to-date 与 Build Cache](11-incremental-build-and-cache.md)
12. [Settings、Project、Init Script 与构建隔离](12-settings-project-and-init-scripts.md)
13. [高级依赖解析与依赖治理](13-advanced-dependency-governance.md)

## 第四阶段：插件开发与大型工程架构
14. [Composite Build 与构建逻辑拆分](14-composite-builds.md)
15. [AGP Variant、Sources 与 Artifacts API](15-agp-variant-artifacts-api.md)
16. [Configuration Cache、并行与项目隔离](16-configuration-cache-and-isolation.md)
17. [Gradle 插件测试、发布与兼容性](17-plugin-testing-and-publishing.md)

## 第五阶段：架构治理与实战
18. [Gradle、AGP、JDK 与 Kotlin 版本治理](18-toolchain-version-governance.md)
19. [构建诊断、日志与性能分析](19-build-diagnostics.md)
20. [构建安全、可复现构建与供应链治理](20-build-security-and-reproducibility.md)
21. [Gradle Architecture Lab：贯穿式实战工程](21-architecture-lab.md)

## 推荐学习顺序

- 入门：01–03。
- 工程化：04–08。
- 原理：09–13。
- 插件：14–17。
- 架构治理：18–20。
- 动手验证：配合 [编号案例 01–06](../cases/README.md) 完成实验。

文档中的版本号是示例基线，不应直接套用到任意项目。升级前必须核对 Gradle、AGP、JDK 和 Kotlin 插件的官方兼容矩阵。
