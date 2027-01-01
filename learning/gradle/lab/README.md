# Gradle Architecture Lab

本目录是 Gradle 案例 01–06 共用的可运行工程。每个案例逐步增加模块或构建能力，不复制出六个互不相关的工程。

## 环境

- JDK 17
- Gradle 9.6.0
- Android SDK Platform 36
- Android SDK Build Tools 36.0.0
- AGP 9.5.0

AGP 9.5.0 官方兼容信息要求 Gradle 9.6.0、JDK 17 和 Build Tools 36.0.0。请查看 [官方发布说明](https://developer.android.com/build/releases/agp-9-5-0-release-notes)。

## 模块

~~~text
lab/
├── app/                         # 01：JVM Application
├── core/
│   ├── domain/                  # 01：纯 JVM Java Library
│   └── common/                  # 02：Android Library
├── android-app/                 # 02–04：Android Application
├── build-logic/                 # 01、02、03、05：included build
├── gradle/libs.versions.toml
├── settings.gradle.kts
└── build.gradle.kts
~~~

## 常用命令

~~~bash
gradle projects
gradle :app:run
gradle :app:generateBuildInfo
gradle :android-app:assembleFreeDebug
gradle :android-app:assembleProRelease
gradle :android-app:testFreeDebugUnitTest
gradle :core:common:testDebugUnitTest
gradle :android-app:lintFreeDebug
gradle :android-app:printFreeDebugVariantInfo
gradle -p build-logic test
~~~

案例步骤和验收题见 [案例总览](../cases/README.md)。课程原理说明见 [课程目录](../lessons/README.md)。

## 依赖治理练习

本工程启用了 Gradle Dependency Locking。完成案例 06 时，按案例文档为实际解析过的配置生成锁文件。Dependency Verification 的校验元数据需要从可信构建中生成并审查，不能手写或猜测校验和。
