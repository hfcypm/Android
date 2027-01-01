# Gradle Architecture Lab

这是课程配套的可运行练习工程。它从一个小型多模块 JVM 工程开始，先隔离 Gradle 核心机制，避免一开始就被 Android SDK、模拟器和业务代码干扰；后续阶段再逐步加入 Android Gradle Plugin、Build Variants、R8 和 Android Components API。

## 环境要求

- JDK 17
- Gradle 9.9.4（本实验基线；升级前先核对 Gradle / JDK 兼容矩阵）
- 可访问 Maven Central 的网络（首次下载 JUnit 依赖时需要）

本仓库首阶段通过 CI 安装固定版本 Gradle。你本机若尚未安装 Gradle，可先安装 Gradle 9.9.4。下一阶段会把 Wrapper 纳入实验，并学习 distribution checksum。

## 工程结构

```text
gradle-architecture-lab/
├── app/                         # 应用入口，依赖 domain
├── core/domain/                 # 可复用 Java Library
├── build-logic/                 # 独立 included build：约定插件和自定义 Task
├── gradle/libs.versions.toml    # 依赖版本目录
├── settings.gradle.kts          # 主 Build 项目结构
├── build.gradle.kts             # 根项目聚合任务
└── gradle.properties            # 缓存和并行实验开关
```

## 第一次运行

在本目录执行：

```bash
gradle --version
gradle projects
gradle tasks --all
gradle :app:run
gradle :app:generateBuildInfo
gradle build
```

预期：
- `:app:run` 输出一条问候信息。
- `:app:generateBuildInfo` 生成 `app/build/generated/build-info.txt`。
- `gradle build` 完成 app 与 domain 的编译和测试。

## 观察构建机制

```bash
gradle :app:build --dry-run
gradle :app:generateBuildInfo
gradle :app:generateBuildInfo --info
gradle :app:build --configuration-cache
gradle :app:build --configuration-cache
gradle :app:generateBuildInfo --build-cache
```

注意：Up-to-date、Build Cache 和 Configuration Cache 是三种不同机制。请结合第 11、16 章记录观察结果，不要只看 BUILD SUCCESSFUL。

## 学习任务

1. 修改 domain 的问候逻辑，观察 app 是否重新编译。
2. 修改自定义 Task 的输入属性，观察输出文件变化。
3. 连续运行生成任务，记录任务状态。
4. 检查 build-logic 中插件如何应用到两个子模块。
5. 暂时移除任务的输入注解，观察 Gradle 为什么可能错误判断任务状态；实验后恢复。
6. 查看 Configuration Cache 报告，定位不兼容访问。

## 当前边界

- 这是 Gradle 核心机制实验，不是可直接发布的 Android App。
- 目前没有签名密钥、真实 Release 配置或 Android SDK 依赖。
- 示例用于教学，不应直接复制为生产插件。
- 不要把真实密钥、访问令牌或个人环境信息写入实验工程。

后续里程碑：
- Lab 02：Android App / Library、Build Types、Product Flavors。
- Lab 03：AGP Variant、Sources 和 Artifacts API。
- Lab 04：R8、测试、Lint、Release 质量门禁。
- Lab 05：插件 TestKit、版本兼容矩阵和发布。
