# Gradle Architecture Lab

这是课程配套的可运行练习工程，分阶段连接 Gradle 核心机制和 Android 构建体系。

## 环境要求

Lab 01（JVM）：JDK 17、Gradle 9.9.4、Maven Central 网络访问。

Lab 02（Android）：JDK 17、Gradle 9.6.0、Android SDK Platform 36、Build Tools 36.0.0，以及 Google Maven / Gradle Plugin Portal 网络访问。

Lab 02 使用 Android Gradle Plugin 9.5.0。官方兼容信息要求 Gradle 9.6.0，AGP 9.5.0 默认使用 JDK 17。参考 [AGP 9.5.0 release notes](https://developer.android.com/build/releases/agp-9-5-0-release-notes) 和 [AGP / Gradle compatibility](https://developer.android.com/build/releases/about-agp)。

> 两个 Lab 阶段分别锁定 Gradle 版本：JVM Lab 使用 9.9.4，Android Lab 使用 9.6.0。不要为了统一版本号而忽略 AGP 兼容矩阵。

## 工程结构

~~~text
gradle-architecture-lab/
├── app/                         # Lab 01：JVM 应用入口
├── android-app/                 # Lab 02：Android Application
├── core/
│   ├── domain/                  # Lab 01：纯 JVM Java Library
│   └── common/                  # Lab 02：Android Library
├── build-logic/                 # included build：约定插件
├── gradle/libs.versions.toml
├── settings.gradle.kts
└── build.gradle.kts
~~~

## Lab 01：Gradle 核心机制

~~~bash
gradle --version
gradle projects
gradle :app:run
gradle :app:generateBuildInfo
gradle build
~~~

预期：JVM app 输出问候语，generateBuildInfo 生成 build-info 文件，build 编译 JVM 模块并执行 domain 单元测试。

## Lab 02：真实 Android 多模块工程

模块关系：

~~~text
:android-app (com.android.application)
  └── :core:common (com.android.library)

:app (JVM application)
  └── :core:domain (Java library)

:build-logic (included build)
  ├── lab.java-library-conventions
  ├── lab.android.application
  └── lab.android.library
~~~

保留 :app 作为 Lab 01 的 JVM 工程，新增 :android-app 作为 Android Application，避免 Android 插件改变原实验模块的任务模型。

打开 Android Studio，选择本目录作为工程导入。确认 Gradle JDK 为 17，并安装 Android SDK Platform 36 与 Build Tools 36.0.0。

~~~bash
gradle projects
gradle :android-app:assembleDebug
gradle :core:common:testDebugUnitTest
gradle :android-app:lintDebug
~~~

预期：
- Android App assembleDebug 生成 Debug APK。
- Android Library testDebugUnitTest 执行本地单元测试。
- Android App lintDebug 执行 Android Lint。
- Activity 通过项目依赖调用 common 模块中的 Java 代码。

## 观察模块边界

1. 修改 core:common 中的 GreetingMessage，观察 Android App 是否需要重新编译。
2. 暂时移除 android-app 对 common 的依赖，观察编译错误。
3. 在 Android Studio Gradle 面板查看 Android Application 与 Android Library 的任务差异。
4. 对比 core:domain 与 core:common：前者是纯 JVM Library，后者由 AGP 作为 Android Library 构建。
5. 查看 build-logic 中三个 convention plugin，理解 JVM、Android App、Android Library 的差异如何被集中管理。

## 当前边界

- Android App 使用原生 Activity 和 TextView，不引入 AndroidX、Compose 或网络依赖，先专注 Gradle / AGP。
- 示例不包含签名密钥、真实 Release 配置或商店发布。
- Variant / Artifacts API 留到 Lab 03。
- 本阶段尚未加入 Gradle Wrapper。当前先使用已安装的指定 Gradle 版本；Wrapper 和 distribution checksum 将作为单独实验补齐。
- 不要把真实密钥、访问令牌或个人环境信息写入实验工程。
