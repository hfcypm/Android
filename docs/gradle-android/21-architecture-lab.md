# 21. Gradle Architecture Lab：贯穿式实战工程

> 目标：把前 20 章的概念变成可以运行、观察、修改和验证的工程实践。

## 1. 为什么需要独立 Lab

只阅读 Gradle DSL 很容易停留在“知道有这个 API”。架构能力需要通过实验建立：改变一个输入，观察任务图、缓存状态、产物和 CI 行为，再解释背后的机制。

Lab 首阶段采用轻量 JVM 多模块工程，目的是隔离 Gradle 核心机制，不要求先安装 Android SDK。后续里程碑再加入 Android Gradle Plugin，避免把 Gradle 原理和 Android 工具链问题混在一起。

## 2. 工程目录

```text
gradle-architecture-lab/
├── app/                         # 应用入口，依赖 domain
├── core/domain/                 # 可复用 Java Library
├── build-logic/                 # 独立 included build
├── gradle/libs.versions.toml    # Version Catalog
├── settings.gradle.kts
├── build.gradle.kts
└── gradle.properties
```

工程代码和逐步实验说明见 [Lab README](../../gradle-architecture-lab/README.md)。

## 3. 第一次运行

环境基线：JDK 17、Gradle 9.2.1。此版本是本实验当前锁定的教学基线，不代表所有 Android 项目都应采用该版本。升级前应核对 AGP 与 Gradle 官方兼容要求。

```bash
cd gradle-architecture-lab
gradle --version
gradle projects
gradle tasks --all
gradle :app:run
gradle :app:generateBuildInfo
gradle build
```

预期结果：
- `:app:run` 输出问候语。
- `:app:generateBuildInfo` 生成 build-info 文件。
- `gradle build` 编译两个模块并执行 domain 单元测试。

## 4. Lab 中的架构设计

- Settings 通过 `include` 管理主 Build 的模块。
- Settings 的 pluginManagement 通过 `includeBuild("build-logic")` 引入独立构建逻辑。
- build-logic 提供 `lab.java-library-conventions` 约定插件。
- 约定插件统一 Java Toolchain、JUnit Platform 和自定义 Task 注册。
- app 依赖 core:domain，演示模块边界和项目依赖。
- GenerateBuildInfoTask 使用 Property、RegularFileProperty 和输入输出注解。

## 5. 实验一：观察项目模型和任务图

```bash
gradle projects
gradle :app:tasks --all
gradle :app:build --dry-run
```

记录：
1. 主 Build 有哪些 Project？
2. `:app:build` 依赖哪些任务？
3. 哪些任务属于生命周期聚合任务？
4. 哪些任务真正执行编译或测试？

## 6. 实验二：观察 Task 输入输出

打开 `build-logic/src/main/kotlin/lab/gradle/GenerateBuildInfoTask.kt`：
- `applicationName` 是 `@Input`。
- `outputFile` 是 `@OutputFile`。
- `@TaskAction` 只使用声明的任务属性完成文件生成。

运行两次：

```bash
gradle :app:generateBuildInfo
gradle :app:generateBuildInfo --info
```

观察第二次任务状态。然后修改 applicationName 的配置值，再运行并检查输出内容。

## 7. 实验三：观察 Configuration Cache 与 Build Cache

```bash
gradle :app:build --configuration-cache
gradle :app:build --configuration-cache
gradle :app:generateBuildInfo --build-cache
```

需要分别记录：
- Configuration Cache 是否复用配置结果。
- Task 是否显示 UP-TO-DATE。
- Task 是否显示 FROM-CACHE。

三者不是同一件事。详细机制参见第 11、16 章。

## 8. 实验四：依赖治理

查看 `gradle/libs.versions.toml` 和模块依赖声明。尝试：
- 增加一个依赖 alias。
- 在依赖声明中使用 alias。
- 运行 `gradle :core:domain:dependencies --configuration testRuntimeClasspath`。
- 使用 `dependencyInsight` 追踪具体依赖版本。

后续阶段再加入 Dependency Locking 和 Dependency Verification，避免在第一天就引入过多配置噪声。

## 9. CI 验证

仓库工作流 `.github/workflows/gradle-architecture-lab.yml` 对 Lab 变更执行：
- JDK 17 配置。
- 固定 Gradle 版本。
- 多模块 build 和测试。
- Configuration Cache / Build Cache 验证。
- 应用运行。
- 生成文件并归档为 CI Artifact。

CI 运行结果以 GitHub Actions 实际状态为准，不能仅凭 workflow 文件存在就认为验证通过。

## 10. 后续里程碑

| 里程碑 | 内容 | 对应章节 |
|---|---|---|
| Lab 01 | JVM 多模块、Convention Plugin、自定义 Task | 09–14 |
| Lab 02 | Android App / Library、Build Types、Flavors | 03–05 |
| Lab 03 | AGP Variant、Sources、Artifacts API | 05、15 |
| Lab 04 | Unit Test、Lint、R8、Release 质量门禁 | 08 |
| Lab 05 | TestKit、插件兼容矩阵和发布 | 17 |
| Lab 06 | 依赖锁定、制品验证、SBOM、可信 CI | 13、20 |

**验收标准：** 能从零运行 Lab，解释项目结构和构建逻辑边界，独立修改一个 Task 输入并验证任务输出、缓存行为和 CI 结果。
