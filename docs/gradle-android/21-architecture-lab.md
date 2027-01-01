# 21. Gradle Architecture Lab：贯穿式实战工程

> 目标：把前 20 章的概念变成可以运行、观察、修改和验证的工程实践。

## 1. 为什么需要独立 Lab

只阅读 Gradle DSL 很容易停留在“知道有这个 API”。架构能力需要通过实验建立：改变一个输入，观察任务图、缓存状态、产物和 CI 行为，再解释背后的机制。

Lab 采用分阶段结构：先用 JVM 多模块工程隔离 Gradle 核心机制，再加入 Android Gradle Plugin，最后深入 Variant、Artifacts、R8 和 Release。这样可以区分 Gradle 自身能力与 Android 工具链能力。

## 2. 工程目录

~~~text
gradle-architecture-lab/
├── app/                         # Lab 01：JVM 应用入口
├── android-app/                 # Lab 02：Android Application
├── core/
│   ├── domain/                  # Lab 01：纯 JVM Java Library
│   └── common/                  # Lab 02：Android Library
├── build-logic/                 # 独立 included build
├── gradle/libs.versions.toml
├── settings.gradle.kts
├── build.gradle.kts
└── gradle.properties
~~~

工程代码和逐步实验说明见 [Lab README](../../gradle-architecture-lab/README.md)。

## 3. Lab 01：Gradle 核心机制

环境基线：JDK 17、Gradle 9.9.4。

~~~bash
cd gradle-architecture-lab
gradle --version
gradle projects
gradle :app:run
gradle :app:generateBuildInfo
gradle build
~~~

重点观察 Settings 如何包含 Project、included build 如何隔离构建逻辑、Convention Plugin 如何统一 Java Library 配置，以及自定义 Task 如何通过 Property 和输入输出注解声明工作。区分 Up-to-date、Build Cache、Configuration Cache。

## 4. Lab 02：Android App 与 Library

Android 阶段独立使用 AGP 9.5.0、Gradle 9.6.0、JDK 17、SDK Platform 36 和 Build Tools 36.0.0。AGP 9.5.0 的官方兼容矩阵要求 Gradle 9.6.0；不要沿用 Lab 01 的 Gradle 9.9.4 来假定所有 AGP 版本都兼容。参考 [AGP 9.5.0 release notes](https://developer.android.com/build/releases/agp-9-5-0-release-notes) 与 [AGP / Gradle compatibility](https://developer.android.com/build/releases/about-agp)。

模块关系：

~~~text
:android-app (com.android.application)
  └── :core:common (com.android.library)

:app (JVM application)
  └── :core:domain (Java library)
~~~

保留 :app 和 :core:domain 作为 JVM 实验，新增 :android-app 和 :core:common 作为 Android 实验。这样可以在同一个仓库里对比 Java Library 与 Android Library 的插件、任务和产物，不会破坏 Lab 01 的命令。

在 Android Studio 中打开 gradle-architecture-lab 目录，选择 JDK 17，并安装 SDK Platform 36 与 Build Tools 36.0.0。命令行验证：

~~~bash
gradle projects
gradle :android-app:assembleDebug
gradle :core:common:testDebugUnitTest
gradle :android-app:lintDebug
~~~

验收：
1. 说明 android-app 与 core:common 分别应用了什么插件。
2. 找到两个 Android Convention Plugin 的配置入口。
3. 解释 App 为什么通过 project dependency 依赖 Library。
4. 找到 Debug APK 的输出位置。
5. 解释 Android Library 与纯 JVM Library 在 Android 资源、Manifest、变体和构建任务上的差异。

## 5. 实验一：观察项目模型和任务图

~~~bash
gradle projects
gradle :app:tasks --all
gradle :app:build --dry-run
gradle :android-app:tasks --all
gradle :android-app:assembleDebug --dry-run
~~~

记录主 Build 有哪些 Project、JVM 与 Android 模块分别有哪些任务、assembleDebug 依赖哪些任务，以及哪些任务属于生命周期聚合任务。

## 6. 实验二：观察 Task 输入输出

打开 build-logic/src/main/kotlin/lab/gradle/GenerateBuildInfoTask.kt：
- applicationName 是 @Input。
- outputFile 是 @OutputFile。
- Task Action 只使用声明的任务属性完成文件生成。

~~~bash
gradle :app:generateBuildInfo
gradle :app:generateBuildInfo --info
~~~

观察第二次任务状态。然后修改 applicationName 的配置值，再运行并检查输出内容。

## 7. 实验三：观察 Configuration Cache 与 Build Cache

~~~bash
gradle :app:build --configuration-cache
gradle :app:build --configuration-cache
gradle :app:generateBuildInfo --build-cache
~~~

分别记录 Configuration Cache 是否复用配置结果、Task 是否显示 UP-TO-DATE、Task 是否显示 FROM-CACHE。三者不是同一件事。

## 8. 实验四：依赖治理

查看 gradle/libs.versions.toml 和模块依赖声明。尝试增加依赖 alias、在依赖声明中使用 alias、运行 core:domain 的 dependencies 任务，并使用 dependencyInsight 追踪具体依赖版本。

后续阶段再加入 Dependency Locking 和 Dependency Verification，避免第一天引入过多配置噪声。

## 9. CI 验证

- gradle-architecture-lab.yml 验证 JVM Lab，使用 JDK 17 和 Gradle 9.9.4。
- gradle-android-lab.yml 验证 Android Lab，安装 Android SDK Platform 36 / Build Tools 36.0.0，使用 JDK 17 和 Gradle 9.6.0。
- Android CI 执行 assembleDebug、Android Library 本地单元测试和 Android Lint。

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

**验收标准：** 能从零运行 JVM 和 Android 两套 Lab，解释项目结构和构建逻辑边界，独立修改一个 Task 输入并验证任务输出、缓存行为和 CI 结果。
