# 21. Gradle Architecture Lab：贯穿式实战工程

> 目标：把前 20 章的概念变成可以运行、观察、修改和验证的工程实践。

完整实战已独立整理到 [Gradle 专题学习包](../README.md)。案例统一编号 01–06，代码集中在同一个 Lab 工程中，后续其他 Android 技术专题不会混入 Gradle 目录。

## 案例路线

| 编号 | 内容 | 关键实践 |
|---|---|---|
| 01 | Gradle 核心机制 | JVM 多模块、included build、Convention Plugin、自定义 Task |
| 02 | Android 多模块工程 | Android Application、Android Library、AGP |
| 03 | Build Variants 与 Variant API | Build Types、Product Flavors、androidComponents.onVariants |
| 04 | 测试、Lint、R8 与 Release | 单元测试、Lint、R8、Release APK |
| 05 | 自定义插件与 TestKit | Plugin API、Task API、功能测试 |
| 06 | 依赖治理与构建供应链 | Dependency Locking、Dependency Verification |

案例入口：[Gradle 编号案例总览](../cases/README.md)。

## 工程结构

代码位于 [learning/gradle/lab](../lab/README.md)，主要模块：

~~~text
lab/
├── app/                         # 01：JVM Application
├── core/
│   ├── domain/                  # 01：纯 JVM Java Library
│   └── common/                  # 02–04：Android Library
├── android-app/                 # 02–04：Android Application
├── build-logic/                 # 01、02、03、05：included build
└── gradle/libs.versions.toml
~~~

## 环境基线

- JDK 17
- Gradle 9.6.0
- Android Gradle Plugin 9.5.0
- Android SDK Platform 36
- Android SDK Build Tools 36.0.0

AGP 9.5.0 的官方兼容信息要求 Gradle 9.6.0、JDK 17 和 Build Tools 36.0.0。版本变化时应重新核对 [AGP 官方发布说明](https://developer.android.com/build/releases/agp-9-5-0-release-notes)。

## CI 验证

仓库使用单一 Gradle 学习工作流，覆盖 JVM 案例、Android 变体、测试、Lint 和 TestKit。CI 通过才代表当前提交的自动化检查完成；文档中列出命令不等于实际构建已通过。

## 后续扩展约定

Gradle 专题新增案例必须使用下一个连续编号，更新案例总览、专题 README、代码和 CI。新的 Android 技术专题应放在独立专题目录，例如未来的 Kotlin、Jetpack Compose 或架构专题，不要放入 Gradle Lab。
